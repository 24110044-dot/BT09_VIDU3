package com.example.vidu3.controller;

import com.example.vidu3.entity.User;
import com.example.vidu3.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Locale;

@Controller
public class ProfileController {
    private final UserRepository users;

    public ProfileController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        User user = users.findByUsername(authentication.getName())
            .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
        String displayName = user.getFullName() == null || user.getFullName().isBlank()
            ? user.getUsername()
            : user.getFullName().trim();
        String roleName = user.getRole().getName();

        model.addAttribute("profileUsername", user.getUsername());
        model.addAttribute("profileEmail", user.getEmail());
        model.addAttribute("profileFullName", displayName);
        model.addAttribute("profileAvatarUrl", user.getAvatarUrl());
        model.addAttribute("profileRole", roleName.startsWith("ROLE_")
            ? roleName.substring("ROLE_".length())
            : roleName);
        model.addAttribute("profileEnabled", user.isEnabled());
        model.addAttribute("profileInitials", initials(displayName));
        return "profile/profile";
    }

    private String initials(String displayName) {
        String[] parts = displayName.trim().split("\\s+");
        if (parts.length > 1) {
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase(Locale.ROOT);
        }
        return displayName.substring(0, Math.min(2, displayName.length())).toUpperCase(Locale.ROOT);
    }
}
