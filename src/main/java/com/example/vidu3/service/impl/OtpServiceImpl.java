package com.example.vidu3.service.impl;

import com.example.vidu3.entity.OtpToken;
import com.example.vidu3.repository.OtpTokenRepository;
import com.example.vidu3.service.EmailService;
import com.example.vidu3.service.OtpService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class OtpServiceImpl implements OtpService {
    private final OtpTokenRepository otpTokens;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public OtpServiceImpl(OtpTokenRepository otpTokens, EmailService emailService, PasswordEncoder passwordEncoder) {
        this.otpTokens = otpTokens;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public OtpToken createAndSend(String email, String type) {
        otpTokens.deleteByEmailAndType(email.toLowerCase(Locale.ROOT), type);
        String otp = String.format("%06d", random.nextInt(1_000_000));
        OtpToken token = new OtpToken();
        token.setEmail(email.toLowerCase(Locale.ROOT));
        token.setOtpHash(passwordEncoder.encode(otp));
        token.setType(type);
        token.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        token.setAttempts(0);
        token.setUsed(false);
        token.setCreatedAt(LocalDateTime.now());
        OtpToken saved = otpTokens.save(token);
        emailService.sendOtp(token.getEmail(), otp, type);
        return saved;
    }

    @Override
    @Transactional
    public boolean verifyAndConsume(String email, String type, String otp) {
        OtpToken token = otpTokens
            .findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc(email.toLowerCase(Locale.ROOT), type)
            .orElseThrow(() -> new IllegalArgumentException("OTP not found or already used"));
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("OTP has expired");
        }
        if (token.getAttempts() >= 5) {
            throw new IllegalArgumentException("Maximum OTP attempts exceeded");
        }
        if (!passwordEncoder.matches(otp, token.getOtpHash())) {
            token.setAttempts(token.getAttempts() + 1);
            otpTokens.save(token);
            throw new IllegalArgumentException("Invalid OTP");
        }
        token.setUsed(true);
        otpTokens.save(token);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasUnusedOtp(String email, String type) {
        return otpTokens.findTopByEmailAndTypeOrderByCreatedAtDesc(
                email.toLowerCase(Locale.ROOT), type)
            .filter(token -> !token.isUsed())
            .isPresent();
    }

    @Override
    @Transactional
    public void resend(String email, String type) {
        createAndSend(email, type);
    }
}
