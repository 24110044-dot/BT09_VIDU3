package com.example.vidu3.service.impl;

import com.example.vidu3.service.EmailService;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {
    private final JavaMailSender mailSender;

    public EmailServiceImpl(JavaMailSender mailSender) { this.mailSender = mailSender; }

    @Override
    public void sendOtp(String email, String otp, String purpose) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject(purpose.equals("REGISTER") ? "IOTSTAR SHOP - Registration OTP" : "IOTSTAR SHOP - Password Reset OTP");
        message.setText("Your OTP is: " + otp + "\nIt expires in 5 minutes.");
        mailSender.send(message);
    }
}
