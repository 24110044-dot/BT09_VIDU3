package com.example.vidu3.controller;

import com.example.vidu3.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class CurrentUserModelAdvice {
    private final UserRepository users;

    public CurrentUserModelAdvice(UserRepository users) {
        this.users = users;
    }

    @ModelAttribute
    public void addHeaderAvatar(Authentication authentication, HttpServletRequest request, Model model) {
        if (!"GET".equals(request.getMethod()) || authentication == null
            || !authentication.isAuthenticated()
            || "anonymousUser".equals(authentication.getPrincipal())) {
            return;
        }
        users.findByUsername(authentication.getName())
            .map(user -> user.getAvatarUrl())
            .filter(url -> !url.isBlank())
            .ifPresent(url -> model.addAttribute("headerAvatarUrl", url));
    }
}
