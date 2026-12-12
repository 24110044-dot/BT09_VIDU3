package com.example.vidu3.dto;

import jakarta.validation.constraints.*;

public class RegisterDTO {
    @NotBlank(message = "Username is required") @Size(max = 50)
    private String username;
    @NotBlank @Email @Size(max = 150)
    private String email;
    @NotBlank @Size(min = 6)
    private String password;
    @NotBlank
    private String confirmPassword;
    @NotBlank @Size(max = 500)
    private String fullName;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
}
