package com.example.vidu3.controller;

import com.example.vidu3.service.ProductService;
import com.example.vidu3.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    private final UserService users;
    private final ProductService products;

    public HomeController(UserService users, ProductService products) {
        this.users = users;
        this.products = products;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("totalUsers", users.countUsers());
        model.addAttribute("totalProducts", products.countProducts());
        return "home";
    }
}
