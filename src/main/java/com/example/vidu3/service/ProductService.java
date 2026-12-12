package com.example.vidu3.service;

import com.example.vidu3.dto.ProductDTO;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

public interface ProductService {
    Page<ProductDTO> findAll(String keyword, int page, int size);
    ProductDTO findById(Long id);
    ProductDTO create(ProductDTO dto, MultipartFile image);
    ProductDTO update(Long id, ProductDTO dto, MultipartFile image);
    void setHidden(Long id, boolean hidden);
    void delete(Long id);
    long countProducts();
    long countByUser(Long userId);
}
