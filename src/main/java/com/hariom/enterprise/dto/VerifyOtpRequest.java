package com.hariom.enterprise.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifyOtpRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email format required")
    private String email;

    @NotBlank(message = "OTP is required")
    private String otp;
}
