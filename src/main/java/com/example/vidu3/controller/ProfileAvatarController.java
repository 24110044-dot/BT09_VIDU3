package com.example.vidu3.controller;

import com.example.vidu3.dto.ProfileAvatarResponse;
import com.example.vidu3.service.ProfileAvatarResult;
import com.example.vidu3.service.ProfileAvatarService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/profile/avatar")
public class ProfileAvatarController {
    private final ProfileAvatarService avatars;

    public ProfileAvatarController(ProfileAvatarService avatars) {
        this.avatars = avatars;
    }

    @PostMapping
    public ProfileAvatarResponse upload(Authentication authentication,
                                        @RequestParam("avatar") MultipartFile image) {
        ProfileAvatarResult result = avatars.updateAvatar(authentication.getName(), image);
        return new ProfileAvatarResponse(result.avatarUrl(), "Avatar đã được cập nhật.", result.warning(), null);
    }

    @DeleteMapping
    public ProfileAvatarResponse delete(Authentication authentication) {
        ProfileAvatarResult result = avatars.removeAvatar(authentication.getName());
        return new ProfileAvatarResponse(result.avatarUrl(), "Đã xóa ảnh đại diện.", result.warning(), null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProfileAvatarResponse> handleInvalidAvatar(IllegalArgumentException exception) {
        return ResponseEntity.badRequest()
            .body(new ProfileAvatarResponse(null, null, null, exception.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ProfileAvatarResponse> handleAvatarStorageFailure(IllegalStateException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
            .body(new ProfileAvatarResponse(null, null, null,
                "Không thể lưu ảnh đại diện vào Cloudinary. Vui lòng thử lại."));
    }
}
