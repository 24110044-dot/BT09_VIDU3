package com.example.vidu3.service;

import org.springframework.web.multipart.MultipartFile;

public interface CloudinaryService {
    CloudinaryUploadResult upload(MultipartFile file);
    CloudinaryUploadResult upload(MultipartFile file, String folder);
    void delete(String publicId);
}
