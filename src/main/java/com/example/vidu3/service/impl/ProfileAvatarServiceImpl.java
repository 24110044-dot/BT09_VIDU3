package com.example.vidu3.service.impl;

import com.example.vidu3.entity.User;
import com.example.vidu3.repository.UserRepository;
import com.example.vidu3.service.CloudinaryService;
import com.example.vidu3.service.CloudinaryUploadResult;
import com.example.vidu3.service.ProfileAvatarResult;
import com.example.vidu3.service.ProfileAvatarService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;

@Service
public class ProfileAvatarServiceImpl implements ProfileAvatarService {
    private static final Logger log = LoggerFactory.getLogger(ProfileAvatarServiceImpl.class);
    private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final UserRepository users;
    private final CloudinaryService cloudinary;

    public ProfileAvatarServiceImpl(UserRepository users, CloudinaryService cloudinary) {
        this.users = users;
        this.cloudinary = cloudinary;
    }

    @Override
    public ProfileAvatarResult updateAvatar(String username, MultipartFile image) {
        validateImage(image);
        User user = findUser(username);
        CloudinaryUploadResult uploaded = cloudinary.upload(image, "shop/avatars");
        String oldPublicId = user.getAvatarPublicId();

        user.setAvatarUrl(uploaded.imageUrl());
        user.setAvatarPublicId(uploaded.publicId());
        try {
            users.save(user);
        } catch (RuntimeException saveFailure) {
            try {
                cloudinary.delete(uploaded.publicId());
            } catch (RuntimeException cleanupFailure) {
                saveFailure.addSuppressed(cleanupFailure);
                log.error("Failed to remove newly uploaded avatar after database save failure", cleanupFailure);
            }
            throw saveFailure;
        }

        String warning = deleteOldAvatar(oldPublicId, uploaded.publicId());
        return new ProfileAvatarResult(uploaded.imageUrl(), warning);
    }

    @Override
    public ProfileAvatarResult removeAvatar(String username) {
        User user = findUser(username);
        String oldPublicId = user.getAvatarPublicId();
        user.setAvatarUrl(null);
        user.setAvatarPublicId(null);
        users.save(user);
        return new ProfileAvatarResult(null, deleteOldAvatar(oldPublicId, null));
    }

    private User findUser(String username) {
        return users.findByUsername(username)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
    }

    private void validateImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn một tệp ảnh không rỗng.");
        }
        if (image.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("Ảnh phải có dung lượng tối đa 10 MB.");
        }
        String contentType = image.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Chỉ hỗ trợ ảnh JPG, PNG hoặc WEBP.");
        }
        if (!hasMatchingImageSignature(image, contentType)) {
            throw new IllegalArgumentException("Nội dung ảnh không khớp với định dạng tệp.");
        }
    }

    private boolean hasMatchingImageSignature(MultipartFile image, String contentType) {
        try (InputStream input = image.getInputStream()) {
            byte[] header = input.readNBytes(12);
            return switch (contentType) {
                case "image/jpeg" -> header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
                case "image/png" -> header.length >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47
                    && header[4] == 0x0D && header[5] == 0x0A
                    && header[6] == 0x1A && header[7] == 0x0A;
                case "image/webp" -> header.length >= 12
                    && header[0] == 0x52 && header[1] == 0x49
                    && header[2] == 0x46 && header[3] == 0x46
                    && header[8] == 0x57 && header[9] == 0x45
                    && header[10] == 0x42 && header[11] == 0x50;
                default -> false;
            };
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể đọc tệp ảnh đại diện.", ex);
        }
    }

    private String deleteOldAvatar(String oldPublicId, String newPublicId) {
        if (oldPublicId == null || oldPublicId.isBlank() || oldPublicId.equals(newPublicId)) return null;
        try {
            cloudinary.delete(oldPublicId);
            return null;
        } catch (RuntimeException ex) {
            log.error("Avatar metadata was updated, but the old Cloudinary image could not be deleted: {}",
                oldPublicId, ex);
            return "Avatar đã được cập nhật, nhưng ảnh cũ chưa thể xóa khỏi Cloudinary.";
        }
    }
}
