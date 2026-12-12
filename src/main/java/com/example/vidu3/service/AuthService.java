package com.example.vidu3.service;

import com.example.vidu3.dto.RegisterDTO;

public interface AuthService {
    void register(RegisterDTO dto);
    void verifyRegisterOtp(String email, String otp);
    void forgotPassword(String email);
    void resetPassword(String email, String otp, String password, String confirmPassword);
}
