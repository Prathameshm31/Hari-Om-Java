package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.ApiResponse;
import com.hariom.enterprise.dto.AuthResponse;
import com.hariom.enterprise.dto.ForgotPasswordRequest;
import com.hariom.enterprise.dto.LoginRequest;
import com.hariom.enterprise.dto.RegisterRequest;
import com.hariom.enterprise.dto.ResendOtpRequest;
import com.hariom.enterprise.dto.ResetPasswordConfirmRequest;
import com.hariom.enterprise.dto.UserIdRequest;
import com.hariom.enterprise.dto.VerifyForgotPasswordOtpRequest;
import com.hariom.enterprise.dto.VerifyOtpRequest;
import com.hariom.enterprise.dto.VerifyOtpResponse;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register-request")
    public ResponseEntity<ApiResponse> registerRequest(@Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.ok(authService.registerRequest(registerRequest));
    }

    @PostMapping("/verify-registration-otp")
    public ResponseEntity<ApiResponse> verifyRegistrationOtp(@Valid @RequestBody VerifyOtpRequest verifyOtpRequest) {
        return ResponseEntity.ok(authService.verifyRegistrationOtp(verifyOtpRequest));
    }

    @PostMapping("/resend-registration-otp")
    public ResponseEntity<ApiResponse> resendRegistrationOtp(@Valid @RequestBody ResendOtpRequest resendOtpRequest) {
        return ResponseEntity.ok(authService.resendRegistrationOtp(resendOtpRequest));
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            AuthResponse response = authService.loginUser(loginRequest);
            return ResponseEntity.ok(response);
        } catch (CustomException e) {
            return ResponseEntity.badRequest().body(new ApiResponse(false, e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse(false, "Invalid credentials"));
        }
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(authService.forgotPassword(request));
    }

    @PostMapping("/verify-forgot-password-otp")
    public ResponseEntity<VerifyOtpResponse> verifyForgotPasswordOtp(@Valid @RequestBody VerifyForgotPasswordOtpRequest request) {
        return ResponseEntity.ok(authService.verifyForgotPasswordOtp(request));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse> resetPassword(@Valid @RequestBody ResetPasswordConfirmRequest request) {
        return ResponseEntity.ok(authService.resetPassword(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logoutUser(@Valid @RequestBody UserIdRequest userIdRequest) {
        return ResponseEntity.ok(authService.logoutUser(userIdRequest.getUserId()));
    }
}
