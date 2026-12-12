package com.example.vidu3.dto;

import jakarta.validation.constraints.*;

public class ResetPasswordDTO {
    @NotBlank @Email
    private String email;
    @NotBlank @Pattern(regexp = "\\d{6}", message = "OTP must contain exactly 6 digits")
    private String otp;
    @NotBlank @Size(min = 6)
    private String password;
    @NotBlank
    private String confirmPassword;
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getOtp() { return otp; }
    public void setOtp(String otp) { this.otp = otp; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
