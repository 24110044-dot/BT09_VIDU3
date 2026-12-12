package com.example.vidu3.controller;

import com.example.vidu3.dto.*;
import com.example.vidu3.service.AuthService;
import com.example.vidu3.service.OtpService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {
    private final AuthService authService;
    private final OtpService otpService;

    public AuthController(AuthService authService, OtpService otpService) {
        this.authService = authService;
        this.otpService = otpService;
    }

    @GetMapping("/login")
    public String login(@RequestParam(required=false) String error,
                        @RequestParam(required=false) String unverified,
                        @RequestParam(required=false) String logout, Model model) {
        model.addAttribute("loginError", error != null);
        model.addAttribute("loginUnverified", unverified != null);
        model.addAttribute("logoutSuccess", logout != null);
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registerDTO", new RegisterDTO());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerDTO") RegisterDTO dto,
                           BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) return "auth/register";
        try {
            authService.register(dto);
            redirect.addAttribute("email", dto.getEmail());
            return "redirect:/verify-otp";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/verify-otp")
    public String verifyForm(@RequestParam(required=false) String email, Model model) {
        VerifyOtpDTO dto = new VerifyOtpDTO();
        dto.setEmail(email);
        model.addAttribute("verifyOtpDTO", dto);
        return "auth/verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verify(@Valid @ModelAttribute("verifyOtpDTO") VerifyOtpDTO dto,
                         BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) return "auth/verify-otp";
        try {
            authService.verifyRegisterOtp(dto.getEmail(), dto.getOtp());
            redirect.addFlashAttribute("success", "Account verified. You can now login.");
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            redirect.addAttribute("email", dto.getEmail());
            return "redirect:/verify-otp";
        }
    }

    @PostMapping("/resend-register-otp")
    public String resend(@RequestParam String email, RedirectAttributes redirect) {
        try {
            otpService.resend(email, "REGISTER");
            redirect.addFlashAttribute("success", "A new OTP has been sent.");
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", "Unable to send OTP.");
        }
        redirect.addAttribute("email", email);
        return "redirect:/verify-otp";
    }

    @GetMapping("/forgot-password")
    public String forgotForm(Model model) {
        model.addAttribute("forgotPasswordDTO", new ForgotPasswordDTO());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgot(@Valid @ModelAttribute("forgotPasswordDTO") ForgotPasswordDTO dto,
                         BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) return "auth/forgot-password";
        authService.forgotPassword(dto.getEmail());
        redirect.addFlashAttribute("success", "If the email exists, an OTP has been sent.");
        redirect.addAttribute("email", dto.getEmail());
        return "redirect:/reset-password";
    }

    @GetMapping("/reset-password")
    public String resetForm(@RequestParam(required=false) String email, Model model) {
        ResetPasswordDTO dto = new ResetPasswordDTO();
        dto.setEmail(email);
        model.addAttribute("resetPasswordDTO", dto);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String reset(@Valid @ModelAttribute("resetPasswordDTO") ResetPasswordDTO dto,
                        BindingResult binding,
                        RedirectAttributes redirect) {
        if (binding.hasErrors()) return "auth/reset-password";
        try {
            authService.resetPassword(dto.getEmail(), dto.getOtp(), dto.getPassword(), dto.getConfirmPassword());
            redirect.addFlashAttribute("success", "Password changed successfully.");
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            redirect.addAttribute("email", dto.getEmail());
            return "redirect:/reset-password";
        }
    }
}
