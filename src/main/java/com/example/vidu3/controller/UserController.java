package com.example.vidu3.controller;

import com.example.vidu3.dto.UserDTO;
import com.example.vidu3.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
public class UserController {
    private final UserService users;

    public UserController(UserService users) { this.users = users; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size, Model model) {
        Page<UserDTO> result = users.findAll(keyword, page, size);
        model.addAttribute("users", result);
        model.addAttribute("keyword", keyword);
        return "users/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        UserDTO dto = new UserDTO();
        dto.setEnabled(true);
        model.addAttribute("userDTO", dto);
        model.addAttribute("editing", false);
        return "users/form";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("userDTO") UserDTO dto,
                         BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) return "users/form";
        try {
            users.create(dto);
            redirect.addFlashAttribute("success", "User created. Default password: 123456.");
            return "redirect:/users";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/users/create";
        }
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("userDTO", users.findById(id));
        model.addAttribute("editing", true);
        return "users/form";
    }

    @PostMapping("/edit/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("userDTO") UserDTO dto,
                         BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) return "users/form";
        try {
            users.update(id, dto);
            redirect.addFlashAttribute("success", "User updated.");
            return "redirect:/users";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/users/edit/" + id;
        }
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            users.delete(id);
            redirect.addFlashAttribute("success", "User deleted.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/users";
    }
}
