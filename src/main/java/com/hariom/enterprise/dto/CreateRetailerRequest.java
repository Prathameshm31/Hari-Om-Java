package com.hariom.enterprise.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateRetailerRequest {

    @NotBlank(message = "Retailer name is required")
    private String fullName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^\\d{10}$", message = "Mobile number should contain 10 digits")
    private String mobileNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email format required")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    private String shopName;

    private String companyName;

    private String address;

    private String city;

    private String state;

    private String pincode;

    private String gstNumber;

    private String panNumber;

    private String profileImageUrl;
}
