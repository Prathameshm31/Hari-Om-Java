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

    public void sendOrderApprovedEmail(String retailerName, String email, String orderNumber) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setFrom(adminEmail);
        message.setSubject("Your Order Has Been Approved");

        String body = "Dear " + retailerName + ",\n\n"
                + "Your order has been approved successfully.\n\n"
                + "Order Number:\n"
                + orderNumber + "\n\n"
                + "Status:\nAPPROVED\n\n"
                + "Our team will contact you shortly regarding delivery.\n\n"
                + "Thank you for choosing Hari Om Enterprises.";

        message.setText(body);
        mailSender.send(message);
    }

    public void sendOrderRejectedEmail(String retailerName, String email, String orderNumber, String reason) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setFrom(adminEmail);
        message.setSubject("Your Order Has Been Rejected");

        String body = "Dear " + retailerName + ",\n\n"
                + "Unfortunately, your order could not be approved.\n\n"
                + "Order Number:\n"
                + orderNumber + "\n\n"
                + "Status:\nREJECTED\n\n"
                + "Reason:\n"
                + reason + "\n\n"
                + "If you need more information, please contact Hari Om Enterprises.\n\n"
                + "Thank you.";

        message.setText(body);
        mailSender.send(message);
    }
}
