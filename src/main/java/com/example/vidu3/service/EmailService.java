package com.example.vidu3.service;

public interface EmailService {
    void sendOtp(String email, String otp, String purpose);
}
