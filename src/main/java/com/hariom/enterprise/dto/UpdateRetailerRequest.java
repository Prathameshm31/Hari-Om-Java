package com.hariom.enterprise.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateRetailerRequest {
    private String fullName;

    @Size(min = 10, max = 15, message = "Mobile number must be 10 to 15 digits")
    private String mobileNumber;

    @Email(message = "Invalid email address")
    private String email;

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
