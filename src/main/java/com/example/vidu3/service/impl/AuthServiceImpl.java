package com.example.vidu3.service.impl;

import com.example.vidu3.dto.RegisterDTO;
import com.example.vidu3.entity.User;
import com.example.vidu3.repository.RoleRepository;
import com.example.vidu3.repository.UserRepository;
import com.example.vidu3.service.AuthService;
import com.example.vidu3.service.OtpService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthServiceImpl implements AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;

    public AuthServiceImpl(UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder, OtpService otpService) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
    }

    @Override
    @Transactional
    public void register(RegisterDTO dto) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Password and confirmation do not match");
        }
        String normalizedUsername = dto.getUsername().trim();
        String normalizedEmail = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        Optional<User> existingUser = users.findByUsername(normalizedUsername);
        if (existingUser.isPresent()) {
            User pendingUser = existingUser.get();
            boolean sameEmail = normalizedEmail.equals(
                pendingUser.getEmail().trim().toLowerCase(Locale.ROOT));
            if (!pendingUser.isEnabled() && sameEmail
                    && otpService.hasUnusedOtp(normalizedEmail, "REGISTER")) {
                otpService.resend(normalizedEmail, "REGISTER");
                return;
            }
            throw new IllegalArgumentException("Username already exists");
        }
        if (users.existsByEmail(normalizedEmail)) throw new IllegalArgumentException("Email already exists");

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setFullName(dto.getFullName().trim());
        user.setEnabled(false);
        user.setRole(roles.findByName("ROLE_USER")
            .orElseThrow(() -> new IllegalStateException("ROLE_USER is missing in database")));
        users.save(user);
        otpService.createAndSend(normalizedEmail, "REGISTER");
    }

    @Override
    @Transactional
    public void verifyRegisterOtp(String email, String otp) {
        otpService.verifyAndConsume(email, "REGISTER", otp);
        User user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        user.setEnabled(true);
        users.save(user);
    }

    @Override
    @Transactional
    public void forgotPassword(String email) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.findByEmail(normalized).isPresent()) {
            otpService.createAndSend(normalized, "RESET_PASSWORD");
        }
    }

    @Override
    @Transactional
    public void resetPassword(String email, String otp, String password, String confirmPassword) {
        if (!password.equals(confirmPassword)) throw new IllegalArgumentException("Password and confirmation do not match");
        otpService.verifyAndConsume(email, "RESET_PASSWORD", otp);
        User user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        user.setPassword(passwordEncoder.encode(password));
        users.save(user);
    }
}
