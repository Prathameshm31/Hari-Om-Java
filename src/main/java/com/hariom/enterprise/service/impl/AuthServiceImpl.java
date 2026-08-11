package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.ApiResponse;
import com.hariom.enterprise.dto.AuthResponse;
import com.hariom.enterprise.dto.ForgotPasswordRequest;
import com.hariom.enterprise.dto.LoginRequest;
import com.hariom.enterprise.dto.RegisterRequest;
import com.hariom.enterprise.dto.ResendOtpRequest;
import com.hariom.enterprise.dto.ResetPasswordConfirmRequest;
import com.hariom.enterprise.dto.VerifyForgotPasswordOtpRequest;
import com.hariom.enterprise.dto.VerifyOtpRequest;
import com.hariom.enterprise.dto.VerifyOtpResponse;
import com.hariom.enterprise.dto.UserDto;
import com.hariom.enterprise.entity.NotificationType;
import com.hariom.enterprise.entity.PasswordResetToken;
import com.hariom.enterprise.entity.RegistrationOtpRequest;
import com.hariom.enterprise.entity.RegistrationStatus;
import com.hariom.enterprise.entity.Role;
import com.hariom.enterprise.entity.User;
import com.hariom.enterprise.entity.UserStatus;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.repository.PasswordResetTokenRepository;
import com.hariom.enterprise.repository.RegistrationOtpRequestRepository;
import com.hariom.enterprise.repository.UserRepository;
import com.hariom.enterprise.security.JwtUtils;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.AuthService;
import com.hariom.enterprise.service.EmailService;
import com.hariom.enterprise.service.NotificationService;
import com.hariom.enterprise.service.RetailerTrackingService;
import com.hariom.enterprise.util.OtpGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private static final int OTP_VALIDITY_MINUTES = 5;
    private static final int MAX_RESEND_ATTEMPTS = 3;
    private static final int RESET_OTP_VALIDITY_MINUTES = 5;
    private static final int RESET_TOKEN_VALIDITY_MINUTES = 10;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RegistrationOtpRequestRepository registrationOtpRequestRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private RetailerTrackingService retailerTrackingService;

    @Autowired
    private NotificationService notificationService;

    @Override
    public ApiResponse registerRequest(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new CustomException("Email already exists.");
        }
        if (userRepository.existsByMobileNumber(request.getMobileNumber())) {
            throw new CustomException("Mobile number already exists.");
        }
        if (registrationOtpRequestRepository.existsByEmailAndStatus(request.getEmail(), RegistrationStatus.PENDING)) {
            throw new CustomException("An approval request is already pending for this email. Please use the resend OTP option.");
        }

        String otp = OtpGenerator.generateOtp();

        RegistrationOtpRequest otpRequest = RegistrationOtpRequest.builder()
                .fullName(request.getFullName())
                .companyName(request.getCompanyName())
                .mobileNumber(request.getMobileNumber())
                .email(request.getEmail())
                .password(encoder.encode(request.getPassword()))
                .otp(encoder.encode(otp))
                .otpExpiryTime(LocalDateTime.now().plusMinutes(OTP_VALIDITY_MINUTES))
                .status(RegistrationStatus.PENDING)
                .resendAttempts(0)
                .build();

        registrationOtpRequestRepository.save(otpRequest);

        try {
            emailService.sendRegistrationApprovalOtp(request.getFullName(), request.getEmail(), request.getMobileNumber(), otp);
        } catch (Exception e) {
            registrationOtpRequestRepository.delete(otpRequest);
            throw new CustomException("Failed to send approval OTP email. Please try again.");
        }

        return new ApiResponse(true, "Registration request submitted. OTP sent to admin for approval.");
    }

    @Override
    public ApiResponse verifyRegistrationOtp(VerifyOtpRequest request) {
        RegistrationOtpRequest otpRequest = registrationOtpRequestRepository
                .findByEmailAndStatus(request.getEmail(), RegistrationStatus.PENDING)
                .orElseThrow(() -> new CustomException("No pending approval request found for this email."));

        if (otpRequest.getOtpExpiryTime().isBefore(LocalDateTime.now())) {
            otpRequest.setStatus(RegistrationStatus.EXPIRED);
            registrationOtpRequestRepository.save(otpRequest);
            throw new CustomException("Admin declined the request. Please contact Hari Om admin.");
        }

        if (!encoder.matches(request.getOtp(), otpRequest.getOtp())) {
            throw new CustomException("Invalid OTP. Please try again.");
        }

        if (userRepository.existsByEmail(otpRequest.getEmail()) || userRepository.existsByMobileNumber(otpRequest.getMobileNumber())) {
            otpRequest.setStatus(RegistrationStatus.REJECTED);
            registrationOtpRequestRepository.save(otpRequest);
            throw new CustomException("User with this email or mobile number already exists.");
        }

        User user = User.builder()
                .fullName(otpRequest.getFullName())
                .companyName(otpRequest.getCompanyName())
                .mobileNumber(otpRequest.getMobileNumber())
                .email(otpRequest.getEmail())
                .password(otpRequest.getPassword())
                .role(Role.USER)
                .isActive(true)
                .build();

        userRepository.save(user);

        retailerTrackingService.ensureRetailerForUser(user);

        otpRequest.setStatus(RegistrationStatus.APPROVED);
        registrationOtpRequestRepository.delete(otpRequest);

        notificationService.create(user.getId(),
                "Welcome to Hari Om Enterprises",
                "Your account was created successfully. Start placing orders and earning rewards.",
                NotificationType.ACCOUNT, "/");

        return new ApiResponse(true, "Registration successful. Please log in to continue.");
    }

    @Override
    @Transactional
    public ApiResponse resendRegistrationOtp(ResendOtpRequest request) {
        RegistrationOtpRequest otpRequest = registrationOtpRequestRepository
                .findByEmailAndStatus(request.getEmail(), RegistrationStatus.PENDING)
                .orElseThrow(() -> new CustomException("No pending approval request found for this email."));

        if (otpRequest.getResendAttempts() >= MAX_RESEND_ATTEMPTS) {
            throw new CustomException("Maximum OTP resend attempts reached. Please contact Hari Om admin.");
        }

        String newOtp = OtpGenerator.generateOtp();
        otpRequest.setOtp(encoder.encode(newOtp));
        otpRequest.setOtpExpiryTime(LocalDateTime.now().plusMinutes(OTP_VALIDITY_MINUTES));
        otpRequest.setResendAttempts(otpRequest.getResendAttempts() + 1);
        registrationOtpRequestRepository.save(otpRequest);

        try {
            emailService.sendRegistrationApprovalOtp(otpRequest.getFullName(), otpRequest.getEmail(), otpRequest.getMobileNumber(), newOtp);
        } catch (Exception e) {
            throw new CustomException("Failed to send approval OTP email. Please try again.");
        }

        return new ApiResponse(true, "New OTP sent to admin for approval.");
    }

    @Override
    public AuthResponse loginUser(LoginRequest request) {
        String email = request.getEmailOrMobile();
        User user = userRepository.findByEmail(email)
            .orElseGet(() -> userRepository.findByMobileNumber(email)
                .orElseThrow(() -> new CustomException("Invalid credentials")));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new CustomException("Your account is inactive. Please contact Hari Om admin.");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getEmail(), request.getPassword()));

        user.setStatus(UserStatus.ONLINE);
        user.setLastLoginTime(LocalDateTime.now());
        userRepository.save(user);

        retailerTrackingService.recordLogin(user, null, null);

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        UserDto userDto = UserDto.builder()
                .id(userDetails.getId())
                .name(userDetails.getFullName())
                .email(userDetails.getUsername())
                .companyName(userDetails.getCompanyName())
                .role(userDetails.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""))
                .isActive(Boolean.TRUE.equals(user.getIsActive()))
                .status(user.getStatus().name())
                .lastLoginTime(user.getLastLoginTime() != null ? user.getLastLoginTime().toString() : null)
                .lastLogoutTime(user.getLastLogoutTime() != null ? user.getLastLogoutTime().toString() : null)
                .build();

        return AuthResponse.builder()
                .token(jwt)
                .user(userDto)
                .build();
    }

    @Override
    public ApiResponse logoutUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException("User not found."));
        user.setStatus(UserStatus.OFFLINE);
        user.setLastLogoutTime(LocalDateTime.now());
        userRepository.save(user);
        retailerTrackingService.recordLogout(user);
        return new ApiResponse(true, "Logout successful");
    }

    @Override
    public ApiResponse heartbeat(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException("User not found."));
        UserStatus previous = user.getStatus();
        user.setStatus(UserStatus.ONLINE);
        user.setLastLoginTime(LocalDateTime.now());
        userRepository.save(user);
        if (previous != UserStatus.ONLINE) {
            retailerTrackingService.recordLogin(user, null, null);
        }
        return new ApiResponse(true, "Heartbeat received");
    }

    private User resolveByIdentifier(String identifier) {
        return userRepository.findByEmail(identifier)
                .orElseGet(() -> userRepository.findByMobileNumber(identifier).orElse(null));
    }

    private static final String GENERIC_RESPONSE =
            "If an account exists with that email/mobile number, an OTP has been sent to your registered email.";

    @Override
    @Transactional
    public ApiResponse forgotPassword(ForgotPasswordRequest request) {
        String identifier = request.getEmailOrMobile().trim();
        User user = resolveByIdentifier(identifier);

        // Never reveal whether an account exists. Inactive accounts are treated
        // the same as non-existent ones.
        if (user == null || !Boolean.TRUE.equals(user.getIsActive())) {
            return new ApiResponse(true, GENERIC_RESPONSE);
        }

        // Rate limit: enforce a cooldown between OTP requests.
        passwordResetTokenRepository.findByUserIdOrderByIdDesc(user.getId()).ifPresent(existing -> {
            if (existing.getLastSentAt() != null
                    && existing.getLastSentAt().isAfter(LocalDateTime.now().minusSeconds(RESEND_COOLDOWN_SECONDS))) {
                throw new CustomException("Too many requests. Please wait a moment before trying again.");
            }
        });

        String otp = OtpGenerator.generateOtp();

        // Invalidate any previous reset tokens/OTPs for this user.
        passwordResetTokenRepository.deleteByUserId(user.getId());

        PasswordResetToken token = PasswordResetToken.builder()
                .userId(user.getId())
                .otpHash(encoder.encode(otp))
                .otpExpiryTime(LocalDateTime.now().plusMinutes(RESET_OTP_VALIDITY_MINUTES))
                .used(false)
                .resendAttempts(0)
                .lastSentAt(LocalDateTime.now())
                .build();
        passwordResetTokenRepository.save(token);

        try {
            emailService.sendForgotPasswordOtp(user.getFullName(), user.getEmail(), otp);
        } catch (Exception e) {
            passwordResetTokenRepository.delete(token);
            throw new CustomException("Failed to send the OTP email. Please try again.");
        }

        return new ApiResponse(true, GENERIC_RESPONSE);
    }

    @Override
    public VerifyOtpResponse verifyForgotPasswordOtp(VerifyForgotPasswordOtpRequest request) {
        String identifier = request.getEmailOrMobile().trim();
        User user = resolveByIdentifier(identifier);

        if (user == null) {
            throw new CustomException("Invalid or expired OTP.");
        }

        PasswordResetToken token = passwordResetTokenRepository.findByUserIdOrderByIdDesc(user.getId())
                .orElseThrow(() -> new CustomException("Invalid or expired OTP."));

        if (Boolean.TRUE.equals(token.getUsed())) {
            throw new CustomException("This OTP has already been used. Please request a new one.");
        }
        if (token.getOtpExpiryTime().isBefore(LocalDateTime.now())) {
            throw new CustomException("This OTP has expired. Please request a new one.");
        }
        if (!encoder.matches(request.getOtp(), token.getOtpHash())) {
            throw new CustomException("Invalid OTP. Please try again.");
        }

        String resetToken = UUID.randomUUID().toString().replace("-", "");
        token.setResetToken(resetToken);
        token.setTokenExpiryTime(LocalDateTime.now().plusMinutes(RESET_TOKEN_VALIDITY_MINUTES));
        passwordResetTokenRepository.save(token);

        return VerifyOtpResponse.builder()
                .success(true)
                .message("OTP verified successfully. You can now set a new password.")
                .resetToken(resetToken)
                .build();
    }

    @Override
    @Transactional
    public ApiResponse resetPassword(ResetPasswordConfirmRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new CustomException("Passwords do not match.");
        }

        PasswordResetToken token = passwordResetTokenRepository.findByResetToken(request.getResetToken())
                .orElseThrow(() -> new CustomException("Invalid or expired reset link. Please start over."));

        if (Boolean.TRUE.equals(token.getUsed())) {
            throw new CustomException("This reset link has already been used. Please start over.");
        }
        if (token.getTokenExpiryTime() == null || token.getTokenExpiryTime().isBefore(LocalDateTime.now())) {
            throw new CustomException("This reset link has expired. Please start over.");
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new CustomException("Account not found."));

        user.setPassword(encoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Invalidate this and all other reset tokens for the user so OTPs/tokens
        // can never be reused.
        passwordResetTokenRepository.deleteByUserId(user.getId());

        return new ApiResponse(true, "Your password has been reset successfully. Please log in with your new password.");
    }
}
