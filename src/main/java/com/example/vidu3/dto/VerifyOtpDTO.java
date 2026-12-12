package com.example.vidu3.dto;

import jakarta.validation.constraints.*;

public class VerifyOtpDTO {
    @NotBlank @Email
    private String email;
    @NotBlank @Pattern(regexp = "\\d{6}", message = "OTP must contain exactly 6 digits")
    private String otp;
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getOtp() { return otp; }
    public void setOtp(String otp) { this.otp = otp; }
}
