package com.hariom.enterprise.service;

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

public interface AuthService {
    ApiResponse registerRequest(RegisterRequest registerRequest);
    ApiResponse verifyRegistrationOtp(VerifyOtpRequest verifyOtpRequest);
    ApiResponse resendRegistrationOtp(ResendOtpRequest resendOtpRequest);
    AuthResponse loginUser(LoginRequest loginRequest);
    ApiResponse logoutUser(Long userId);
    ApiResponse heartbeat(Long userId);
    ApiResponse forgotPassword(ForgotPasswordRequest forgotPasswordRequest);
    VerifyOtpResponse verifyForgotPasswordOtp(VerifyForgotPasswordOtpRequest verifyForgotPasswordOtpRequest);
    ApiResponse resetPassword(ResetPasswordConfirmRequest resetPasswordConfirmRequest);
}
