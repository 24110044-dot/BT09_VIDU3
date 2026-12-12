package com.example.vidu3.service.impl;

import com.example.vidu3.dto.ProductDTO;
import com.example.vidu3.entity.Product;
import com.example.vidu3.entity.User;
import com.example.vidu3.mapper.ProductMapper;
import com.example.vidu3.repository.ProductRepository;
import com.example.vidu3.repository.UserRepository;
import com.example.vidu3.service.CloudinaryService;
import com.example.vidu3.service.CloudinaryUploadResult;
import com.example.vidu3.service.ProductService;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

@Service
public class ProductServiceImpl implements ProductService {
    private final ProductRepository products;
    private final UserRepository users;
    private final ProductMapper mapper;
    private final CloudinaryService cloudinary;

    public ProductServiceImpl(ProductRepository products, UserRepository users, ProductMapper mapper,
                              CloudinaryService cloudinary) {
        this.products = products;
        this.users = users;
        this.mapper = mapper;
        this.cloudinary = cloudinary;
    }

    @Override
    public Page<ProductDTO> findAll(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
            Sort.by(Sort.Direction.DESC, "id"));
        return products.search(keyword == null ? null : keyword.trim(), isAdmin(), pageable).map(mapper::toDto);
    }

    @Override
    public ProductDTO findById(Long id) {
        Product product = products.findWithUserById(id)
            .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        ensureVisibleToCurrentUser(product);
        return mapper.toDto(product);
    }

    @Override
    @Transactional
    public ProductDTO create(ProductDTO dto, MultipartFile image) {
        if (dto.getPrice() == null || dto.getPrice().signum() < 0) {
            throw new IllegalArgumentException("Price must not be negative");
        }
        User owner = currentUser();
        Product product = mapper.toEntity(dto);
        product.setName(dto.getName().trim());
        product.setDescription(dto.getDescription());
        product.setPrice(dto.getPrice());
        product.setCreatedAt(LocalDateTime.now());
        product.setUser(owner);
        if (image != null && !image.isEmpty()) {
            CloudinaryUploadResult upload = cloudinary.upload(image);
            product.setImageUrl(upload.imageUrl() + "|" + upload.publicId());
        }
        return mapper.toDto(products.save(product));
    }

    @Override
    @Transactional
    public ProductDTO update(Long id, ProductDTO dto, MultipartFile image) {
        Product product = products.findById(id).orElseThrow(() -> new IllegalArgumentException("Product not found"));
        assertCanManage(product);
        if (dto.getPrice() == null || dto.getPrice().signum() < 0) {
            throw new IllegalArgumentException("Price must not be negative");
        }
        String oldImage = product.getImageUrl();
        CloudinaryUploadResult newUpload = null;
        if (image != null && !image.isEmpty()) newUpload = cloudinary.upload(image);

        product.setName(dto.getName().trim());
        product.setDescription(dto.getDescription());
        product.setPrice(dto.getPrice());
        if (newUpload != null) product.setImageUrl(newUpload.imageUrl() + "|" + newUpload.publicId());
        Product saved = products.save(product);

        if (newUpload != null) {
            String oldPublicId = publicId(oldImage);
            if (oldPublicId != null) cloudinary.delete(oldPublicId);
        }
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = products.findById(id).orElseThrow(() -> new IllegalArgumentException("Product not found"));
        assertCanManage(product);
        products.delete(product);
        String publicId = publicId(product.getImageUrl());
        if (publicId != null) cloudinary.delete(publicId);
    }

    @Override
    @Transactional
    public void setHidden(Long id, boolean hidden) {
        if (!isAdmin()) {
            throw new org.springframework.security.access.AccessDeniedException("Only administrators can hide products");
        }
        Product product = products.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        product.setHidden(hidden);
        products.save(product);
    }

    private User currentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return users.findByUsername(username)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
    }

    private void assertCanManage(Product product) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        ensureVisibleToCurrentUser(product);
        if (!isAdmin() && !product.getUser().getUsername().equals(authentication.getName())) {
            throw new IllegalArgumentException("You can only manage your own products");
        }
    }

    private void ensureVisibleToCurrentUser(Product product) {
        if (product.isHidden() && !isAdmin()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
    }

    private boolean isAdmin() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private String publicId(String imageUrl) {
        if (imageUrl == null) return null;
        int separator = imageUrl.indexOf('|');
        return separator >= 0 ? imageUrl.substring(separator + 1) : null;
    }

    @Override public long countProducts() { return isAdmin() ? products.count() : products.countByHiddenFalse(); }
    @Override public long countByUser(Long userId) { return products.countByUserId(userId); }
}
