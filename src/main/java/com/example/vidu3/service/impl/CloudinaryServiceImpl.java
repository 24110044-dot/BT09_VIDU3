package com.example.vidu3.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.example.vidu3.service.CloudinaryService;
import com.example.vidu3.service.CloudinaryUploadResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@Service
public class CloudinaryServiceImpl implements CloudinaryService {
    private static final Logger log = LoggerFactory.getLogger(CloudinaryServiceImpl.class);
    private final Cloudinary cloudinary;

    public CloudinaryServiceImpl(Cloudinary cloudinary) { this.cloudinary = cloudinary; }

    @Override
    public CloudinaryUploadResult upload(MultipartFile file) {
        return upload(file, "shop/products");
    }

    @Override
    public CloudinaryUploadResult upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Image file is empty");
        if (file.getSize() > 10 * 1024 * 1024) throw new IllegalArgumentException("Image exceeds 10MB");
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Only image files are allowed");
        }
        if (folder == null || folder.isBlank()) throw new IllegalArgumentException("Upload folder is required");
        try {
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap("folder", folder, "resource_type", "image"));
            Object imageUrl = result.get("secure_url");
            Object publicId = result.get("public_id");
            if (!(imageUrl instanceof String url) || url.isBlank()
                || !(publicId instanceof String id) || id.isBlank()) {
                throw new IllegalStateException("Cloudinary returned incomplete image metadata");
            }
            return new CloudinaryUploadResult(url, id);
        } catch (Exception ex) {
            log.error("Cloudinary image upload failed", ex);
            throw new IllegalStateException("Cloudinary image upload failed", ex);
        }
    }

    @Override
    public void delete(String publicId) {
        if (publicId == null || publicId.isBlank()) return;
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (Exception ex) {
            log.error("Cloudinary image deletion failed for public ID {}", publicId, ex);
            throw new IllegalStateException("Cloudinary delete failed", ex);
        }
    }
}
