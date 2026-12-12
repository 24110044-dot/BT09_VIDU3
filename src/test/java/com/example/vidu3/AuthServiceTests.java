package com.example.vidu3;

import com.example.vidu3.dto.RegisterDTO;
import com.example.vidu3.entity.User;
import com.example.vidu3.repository.RoleRepository;
import com.example.vidu3.repository.UserRepository;
import com.example.vidu3.service.OtpService;
import com.example.vidu3.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AuthServiceTests {
    private UserRepository users;
    private OtpService otpService;
    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        otpService = mock(OtpService.class);
        service = new AuthServiceImpl(users, roles, passwordEncoder, otpService);
    }

    @Test
    void resendsRegistrationOtpForMatchingUnverifiedAccount() {
        User pendingUser = user("pending", "pending@example.com", false);
        when(users.findByUsername("pending")).thenReturn(Optional.of(pendingUser));
        when(otpService.hasUnusedOtp("pending@example.com", "REGISTER")).thenReturn(true);

        service.register(registration("pending", "pending@example.com"));

        verify(otpService).resend("pending@example.com", "REGISTER");
        verify(users, never()).save(any(User.class));
    }

    @Test
    void doesNotResendOtpForActiveAccountOrDifferentEmail() {
        User activeUser = user("active", "active@example.com", true);
        when(users.findByUsername("active")).thenReturn(Optional.of(activeUser));

        assertThrows(IllegalArgumentException.class,
            () -> service.register(registration("active", "active@example.com")));

        User pendingUser = user("pending", "pending@example.com", false);
        when(users.findByUsername("pending")).thenReturn(Optional.of(pendingUser));

        assertThrows(IllegalArgumentException.class,
            () -> service.register(registration("pending", "other@example.com")));

        verify(otpService, never()).resend(anyString(), anyString());
    }

    @Test
    void doesNotResendOtpWhenDisabledAccountHasNoUnusedRegistrationOtp() {
        User disabledUser = user("disabled", "disabled@example.com", false);
        when(users.findByUsername("disabled")).thenReturn(Optional.of(disabledUser));
        when(otpService.hasUnusedOtp("disabled@example.com", "REGISTER")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
            () -> service.register(registration("disabled", "disabled@example.com")));

        verify(otpService, never()).resend(anyString(), anyString());
    }

    @Test
    void doesNotChangePasswordWhenResetOtpIsInvalid() {
        doThrow(new IllegalArgumentException("Invalid OTP"))
            .when(otpService).verifyAndConsume("user@example.com", "RESET_PASSWORD", "123456");

        assertThrows(IllegalArgumentException.class,
            () -> service.resetPassword("user@example.com", "123456", "newpass123", "newpass123"));

        verify(users, never()).findByEmail(anyString());
        verify(users, never()).save(any(User.class));
    }

    private User user(String username, String email, boolean enabled) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setEnabled(enabled);
        return user;
    }

    private RegisterDTO registration(String username, String email) {
        RegisterDTO dto = new RegisterDTO();
        dto.setUsername(username);
        dto.setEmail(email);
        dto.setPassword("password123");
        dto.setConfirmPassword("password123");
        dto.setFullName("Test User");
        return dto;
    }
}
