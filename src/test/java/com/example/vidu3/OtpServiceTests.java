package com.example.vidu3;

import com.example.vidu3.entity.OtpToken;
import com.example.vidu3.repository.OtpTokenRepository;
import com.example.vidu3.service.EmailService;
import com.example.vidu3.service.impl.OtpServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OtpServiceTests {
    private OtpTokenRepository repository;
    private EmailService email;
    private OtpServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(OtpTokenRepository.class);
        email = mock(EmailService.class);
        service = new OtpServiceImpl(repository, email, new BCryptPasswordEncoder());
    }

    @Test
    void rejectsExpiredOtp() {
        OtpToken token = token("123456");
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(repository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc("user@example.com", "REGISTER"))
            .thenReturn(Optional.of(token));

        assertThrows(IllegalArgumentException.class,
            () -> service.verifyAndConsume("user@example.com", "REGISTER", "123456"));
    }

    @Test
    void rejectsUsedOtp() {
        when(repository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc("user@example.com", "RESET_PASSWORD"))
            .thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
            () -> service.verifyAndConsume("user@example.com", "RESET_PASSWORD", "123456"));
    }

    @Test
    void marksValidOtpUsed() {
        OtpToken token = token("123456");
        when(repository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc("user@example.com", "REGISTER"))
            .thenReturn(Optional.of(token));
        assertTrue(service.verifyAndConsume("user@example.com", "REGISTER", "123456"));
        assertTrue(token.isUsed());
    }

    @Test
    void detectsUnusedRegistrationOtp() {
        when(repository.findTopByEmailAndTypeOrderByCreatedAtDesc("user@example.com", "REGISTER"))
            .thenReturn(Optional.of(token("123456")));

        assertTrue(service.hasUnusedOtp("user@example.com", "REGISTER"));
    }

    @Test
    void doesNotTreatUsedRegistrationOtpAsPending() {
        OtpToken token = token("123456");
        token.setUsed(true);
        when(repository.findTopByEmailAndTypeOrderByCreatedAtDesc("user@example.com", "REGISTER"))
            .thenReturn(Optional.of(token));

        assertFalse(service.hasUnusedOtp("user@example.com", "REGISTER"));
    }

    private OtpToken token(String otp) {
        OtpToken token = new OtpToken();
        token.setEmail("user@example.com");
        token.setType("REGISTER");
        token.setOtpHash(new BCryptPasswordEncoder().encode(otp));
        token.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        token.setCreatedAt(LocalDateTime.now());
        token.setAttempts(0);
        token.setUsed(false);
        return token;
    }
}
