package com.hariom.enterprise.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${app.admin.email}")
    private String adminEmail;

    public void sendRegistrationApprovalOtp(String fullName, String email, String mobileNumber, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(adminEmail);
        message.setFrom(adminEmail);
        message.setSubject("New User Registration Approval Request");

        String body = "A new user wants to register on Hari Om Enterprises.\n\n"
                + "User Name: " + fullName + "\n"
                + "Email: " + email + "\n"
                + "Mobile Number: " + mobileNumber + "\n\n"
                + "OTP for approval:\n\n"
                + otp + "\n\n"
                + "OTP is valid for 5 minutes.";

        message.setText(body);
        mailSender.send(message);
    }
}
