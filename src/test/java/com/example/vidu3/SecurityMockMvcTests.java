package com.example.vidu3;

import com.example.vidu3.entity.Role;
import com.example.vidu3.entity.Product;
import com.example.vidu3.entity.User;
import com.example.vidu3.repository.ProductRepository;
import com.example.vidu3.repository.RoleRepository;
import com.example.vidu3.repository.UserRepository;
import com.example.vidu3.service.CloudinaryService;
import com.example.vidu3.service.CloudinaryUploadResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class SecurityMockMvcTests {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ProductRepository products;
    @Autowired
    private UserRepository users;
    @Autowired
    private RoleRepository roles;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private CloudinaryService cloudinary;

    @Test
    void anonymousCanOpenPublicPages() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("WELCOME TO")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("TOTAL PRODUCTS")));
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        mockMvc.perform(get("/forgot-password")).andExpect(status().isOk());
    }

    @Test
    void verifyOtpPageRendersSixDigitInputsAndSeparateActions() throws Exception {
        MvcResult result = mockMvc.perform(get("/verify-otp"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/otp-input.js")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Gửi lại mã OTP")))
            .andReturn();

        assertEquals(6, StringUtils.countOccurrencesOf(
            result.getResponse().getContentAsString(), "class=\"otp-digit\""));
    }

    @Test
    void resetPasswordPageRequiresSixOtpDigits() throws Exception {
        MvcResult result = mockMvc.perform(get("/reset-password").param("email", "reset@example.com"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/otp-input.js")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Verify code and change password")))
            .andReturn();

        assertEquals(6, StringUtils.countOccurrencesOf(
            result.getResponse().getContentAsString(), "class=\"otp-digit\""));
    }

    @Test
    @WithMockUser(username = "product-owner", roles = "USER")
    void productCanBeCreatedAndReadBack() throws Exception {
        mockMvc.perform(get("/products/create"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/product-image-preview.js")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("product-image-thumbnail")));

        Role role = roles.findByName("ROLE_USER").orElseGet(() -> {
            Role userRole = new Role();
            userRole.setName("ROLE_USER");
            return roles.save(userRole);
        });
        User user = new User();
        user.setUsername("product-owner");
        user.setEmail("product-owner@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setFullName("Product Owner");
        user.setEnabled(true);
        user.setRole(role);
        users.save(user);

        mockMvc.perform(post("/products/create")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .param("name", "Test product")
                .param("description", "MockMvc product creation")
                .param("price", "49.99"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/products"));

        mockMvc.perform(get("/products"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Test product")));
    }

    @Test
    @WithMockUser(username = "admin-editor", roles = "ADMIN")
    void adminCanOpenProductEditFormWithLazyOwnerLoaded() throws Exception {
        Role adminRole = roles.findByName("ROLE_ADMIN").orElseGet(() -> {
            Role role = new Role();
            role.setName("ROLE_ADMIN");
            return roles.save(role);
        });
        User admin = new User();
        admin.setUsername("admin-editor");
        admin.setEmail("admin-editor@example.com");
        admin.setPassword(passwordEncoder.encode("password123"));
        admin.setFullName("Admin Editor");
        admin.setEnabled(true);
        admin.setRole(adminRole);
        users.save(admin);

        User owner = saveUser("product-owner-edit", "product-owner-edit@example.com", null, null);
        Product product = new Product();
        product.setName("Admin editable product");
        product.setDescription("Edit page lazy owner regression");
        product.setPrice(new BigDecimal("19.99"));
        product.setImageUrl("https://images.example.com/product.png|product-public-id");
        product.setCreatedAt(LocalDateTime.now());
        product.setUser(owner);
        Product savedProduct = products.save(product);

        mockMvc.perform(get("/products/edit/{id}", savedProduct.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Edit Product")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Admin editable product")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("https://images.example.com/product.png")));
    }

    @Test
    @WithMockUser(username = "hide-admin", roles = "ADMIN")
    void adminCanHideAndRestoreProducts() throws Exception {
        Product product = saveProduct("Admin visibility test product", false);

        mockMvc.perform(post("/products/admin/{id}/visibility", product.getId())
                .param("hidden", "true")
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/products"));

        assertEquals(true, products.findById(product.getId()).orElseThrow().isHidden());
        mockMvc.perform(get("/products"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Admin visibility test product")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Hidden")));

        mockMvc.perform(post("/products/admin/{id}/visibility", product.getId())
                .param("hidden", "false")
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().is3xxRedirection());

        assertEquals(false, products.findById(product.getId()).orElseThrow().isHidden());
    }

    @Test
    @WithMockUser(username = "visibility-user", roles = "USER")
    void hiddenProductsAreNotVisibleOrManageableByRegularUsers() throws Exception {
        Product product = saveProduct("User must not see hidden item", true);

        mockMvc.perform(get("/products"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(
                org.hamcrest.Matchers.containsString("User must not see hidden item"))));
        mockMvc.perform(get("/products/edit/{id}", product.getId()))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/products/admin/{id}/visibility", product.getId())
                .param("hidden", "false")
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().isForbidden());

        assertEquals(true, products.findById(product.getId()).orElseThrow().isHidden());
    }

    @Test
    void unverifiedAccountIsRedirectedToOtpGuidance() throws Exception {
        Role role = roles.findByName("ROLE_USER").orElseGet(() -> {
            Role userRole = new Role();
            userRole.setName("ROLE_USER");
            return roles.save(userRole);
        });
        User user = new User();
        user.setUsername("otp-pending");
        user.setEmail("otp-pending@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setFullName("OTP Pending");
        user.setEnabled(false);
        user.setRole(role);
        users.save(user);

        mockMvc.perform(post("/login")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .param("username", "otp-pending")
                .param("password", "password123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?unverified=true"));
    }

    @Test
    void anonymousCannotOpenPrivatePages() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/products")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/profile")).andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "normal", roles = "USER")
    void userCannotOpenUsersAndCanOpenProducts() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isForbidden());
        mockMvc.perform(get("/products")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCanOpenUsers() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "profile-user", roles = "USER")
    void authenticatedUserCanOpenOwnProfile() throws Exception {
        saveUser("profile-user", "profile-user@example.com",
            "https://res.cloudinary.com/demo/avatar.png", "profile-public-id");

        mockMvc.perform(get("/profile"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Profile User")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("profile-user@example.com")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("user-avatar-image")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("https://res.cloudinary.com/demo/avatar.png")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/profile-avatar.js")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("avatar-save")));
    }

    @Test
    @WithMockUser(username = "profile-user", roles = "USER")
    void avatarUploadUpdatesOnlyAuthenticatedUsersAvatar() throws Exception {
        saveUser("profile-user", "profile-user@example.com", "old-avatar", "old-public-id");
        User otherUser = saveUser("other-profile", "other-profile@example.com", null, null);
        MockMultipartFile image = new MockMultipartFile(
            "avatar", "new-avatar.png", "image/png",
            new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4});
        when(cloudinary.upload(any(), eq("shop/avatars")))
            .thenReturn(new CloudinaryUploadResult("https://res.cloudinary.com/demo/avatar.png", "new-public-id"));

        mockMvc.perform(multipart("/profile/avatar")
                .file(image)
                .param("userId", otherUser.getId().toString())
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.avatarUrl").value("https://res.cloudinary.com/demo/avatar.png"));

        User updated = users.findByUsername("profile-user").orElseThrow();
        User unchanged = users.findByUsername("other-profile").orElseThrow();
        assertEquals("new-public-id", updated.getAvatarPublicId());
        assertEquals("https://res.cloudinary.com/demo/avatar.png", updated.getAvatarUrl());
        assertNull(unchanged.getAvatarPublicId());
        assertNull(unchanged.getAvatarUrl());
        verify(cloudinary).delete("old-public-id");
    }

    @Test
    @WithMockUser(username = "profile-user", roles = "USER")
    void deletingAvatarClearsMetadataAndCloudinaryAsset() throws Exception {
        saveUser("profile-user", "profile-user@example.com", "https://cloudinary.test/avatar.jpg", "avatar-to-delete");

        mockMvc.perform(delete("/profile/avatar").with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.avatarUrl").doesNotExist());

        User updated = users.findByUsername("profile-user").orElseThrow();
        assertNull(updated.getAvatarUrl());
        assertNull(updated.getAvatarPublicId());
        verify(cloudinary).delete("avatar-to-delete");
    }

    @Test
    @WithMockUser(username = "profile-user", roles = "USER")
    void avatarUploadRejectsMismatchedImageSignature() throws Exception {
        saveUser("profile-user", "profile-user@example.com", null, null);
        MockMultipartFile invalidImage = new MockMultipartFile(
            "avatar", "fake.png", "image/png", "not a png image".getBytes());

        mockMvc.perform(multipart("/profile/avatar")
                .file(invalidImage)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Nội dung ảnh không khớp với định dạng tệp."));

        verify(cloudinary, never()).upload(any(), any());
    }

    @Test
    @WithMockUser(username = "profile-user", roles = "USER")
    void avatarUploadRejectsFilesOverTenMegabytes() throws Exception {
        saveUser("profile-user", "profile-user@example.com", null, null);
        MockMultipartFile oversizedImage = new MockMultipartFile(
            "avatar", "large.png", "image/png", new byte[10 * 1024 * 1024 + 1]);

        mockMvc.perform(multipart("/profile/avatar")
                .file(oversizedImage)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Ảnh phải có dung lượng tối đa 10 MB."));

        verify(cloudinary, never()).upload(any(), any());
    }

    @Test
    @WithMockUser(username = "profile-user", roles = "USER")
    void avatarUploadRejectsMissingMimeType() throws Exception {
        saveUser("profile-user", "profile-user@example.com", null, null);
        MockMultipartFile missingMimeType = new MockMultipartFile(
            "avatar", "image.png", null, new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47});

        mockMvc.perform(multipart("/profile/avatar")
                .file(missingMimeType)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Chỉ hỗ trợ ảnh JPG, PNG hoặc WEBP."));
    }

    private User saveUser(String username, String email, String avatarUrl, String avatarPublicId) {
        Role role = roles.findByName("ROLE_USER").orElseGet(() -> {
            Role userRole = new Role();
            userRole.setName("ROLE_USER");
            return roles.save(userRole);
        });
        User user = users.findByUsername(username).orElseGet(User::new);
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("password123"));
        user.setFullName(username.equals("profile-user") ? "Profile User" : username);
        user.setEnabled(true);
        user.setRole(role);
        user.setAvatarUrl(avatarUrl);
        user.setAvatarPublicId(avatarPublicId);
        return users.save(user);
    }

    private Product saveProduct(String name, boolean hidden) {
        String uniqueSuffix = UUID.randomUUID().toString();
        User owner = saveUser("owner-" + uniqueSuffix, "owner-" + uniqueSuffix + "@example.com",
            null, null);
        Product product = new Product();
        product.setName(name);
        product.setDescription("Visibility test fixture");
        product.setPrice(new BigDecimal("12.34"));
        product.setCreatedAt(LocalDateTime.now());
        product.setUser(owner);
        product.setHidden(hidden);
        return products.save(product);
    }
}
