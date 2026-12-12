package com.example.vidu3.dto;

import jakarta.validation.constraints.*;

public class UserDTO {
    private Long id;
    @NotBlank @Size(max = 50)
    private String username;
    @NotBlank @Email @Size(max = 150)
    private String email;
    @NotBlank @Size(max = 500)
    private String fullName;
    private boolean enabled;
    private String roleName;
    private long productCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public long getProductCount() { return productCount; }
    public void setProductCount(long productCount) { this.productCount = productCount; }
}
