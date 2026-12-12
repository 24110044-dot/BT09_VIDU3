package com.example.vidu3.controller;

import com.example.vidu3.dto.ProductDTO;
import com.example.vidu3.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/products")
public class ProductController {
    private final ProductService products;

    public ProductController(ProductService products) { this.products = products; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size, Model model,
                       Authentication authentication) {
        Page<ProductDTO> result = products.findAll(keyword, page, size);
        model.addAttribute("products", result);
        model.addAttribute("keyword", keyword);
        model.addAttribute("isAdmin", authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
        return "products/list";
    }

    @PostMapping("/admin/{id}/visibility")
    public String setVisibility(@PathVariable Long id, @RequestParam boolean hidden,
                                RedirectAttributes redirect) {
        products.setHidden(id, hidden);
        redirect.addFlashAttribute("success", hidden ? "Product hidden from users." : "Product is visible again.");
        return "redirect:/products";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("productDTO", new ProductDTO());
        model.addAttribute("editing", false);
        return "products/form";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("productDTO") ProductDTO dto,
                         BindingResult binding,
                         @RequestParam(value="image", required=false) MultipartFile image,
                         RedirectAttributes redirect) {
        if (binding.hasErrors()) return "products/form";
        try {
            products.create(dto, image);
            redirect.addFlashAttribute("success", "Product created.");
            return "redirect:/products";
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/products/create";
        }
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("productDTO", products.findById(id));
        model.addAttribute("editing", true);
        return "products/form";
    }

    @PostMapping("/edit/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("productDTO") ProductDTO dto,
                         BindingResult binding,
                         @RequestParam(value="image", required=false) MultipartFile image,
                         RedirectAttributes redirect) {
        if (binding.hasErrors()) return "products/form";
        try {
            products.update(id, dto, image);
            redirect.addFlashAttribute("success", "Product updated.");
            return "redirect:/products";
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/products/edit/" + id;
        }
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            products.delete(id);
            redirect.addFlashAttribute("success", "Product deleted.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/products";
    }
}
