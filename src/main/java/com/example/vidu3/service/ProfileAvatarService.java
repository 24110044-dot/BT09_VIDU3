package com.example.vidu3.service;

import org.springframework.web.multipart.MultipartFile;

public interface ProfileAvatarService {
    ProfileAvatarResult updateAvatar(String username, MultipartFile image);
    ProfileAvatarResult removeAvatar(String username);
}
