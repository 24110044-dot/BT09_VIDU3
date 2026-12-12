package com.example.vidu3.service;

import com.example.vidu3.entity.OtpToken;

public interface OtpService {
    OtpToken createAndSend(String email, String type);
    boolean verifyAndConsume(String email, String type, String otp);
    boolean hasUnusedOtp(String email, String type);
    void resend(String email, String type);
}
