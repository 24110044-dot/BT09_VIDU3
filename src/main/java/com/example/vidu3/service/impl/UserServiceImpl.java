package com.example.vidu3.service.impl;

import com.example.vidu3.dto.UserDTO;
import com.example.vidu3.entity.User;
import com.example.vidu3.mapper.UserMapper;
import com.example.vidu3.repository.RoleRepository;
import com.example.vidu3.repository.UserRepository;
import com.example.vidu3.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final String defaultPassword;

    public UserServiceImpl(UserRepository users, RoleRepository roles, UserMapper mapper,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.default-password:123456}") String defaultPassword) {
        this.users = users;
        this.roles = roles;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.defaultPassword = defaultPassword;
    }

    @Override
    public Page<UserDTO> findAll(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
            Sort.by(Sort.Direction.DESC, "id"));
        return users.search(keyword == null ? null : keyword.trim(), pageable)
            .map(this::toDto);
    }

    @Override
    public UserDTO findById(Long id) {
        return toDto(users.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found")));
    }

    private UserDTO toDto(User user) {
        UserDTO dto = mapper.toDto(user);
        dto.setProductCount(users.countProductsByUserId(user.getId()));
        return dto;
    }

    @Override
    @Transactional
    public UserDTO create(UserDTO dto) {
        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (users.existsByUsername(username)) throw new IllegalArgumentException("Username already exists");
        if (users.existsByEmail(email)) throw new IllegalArgumentException("Email already exists");
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(dto.getFullName().trim());
        user.setEnabled(dto.isEnabled());
        user.setPassword(passwordEncoder.encode(defaultPassword));
        String roleName = dto.getRoleName() == null ? "ROLE_USER" : dto.getRoleName();
        user.setRole(roles.findByName(roleName)
            .orElseThrow(() -> new IllegalArgumentException("Invalid role")));
        return toDto(users.save(user));
    }

    @Override
    @Transactional
    public UserDTO update(Long id, UserDTO dto) {
        User user = users.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found"));
        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!username.equals(user.getUsername()) && users.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (!email.equalsIgnoreCase(user.getEmail()) && users.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists");
        }
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(dto.getFullName().trim());
        user.setEnabled(dto.isEnabled());
        if (dto.getRoleName() != null) {
            user.setRole(roles.findByName(dto.getRoleName())
                .orElseThrow(() -> new IllegalArgumentException("Invalid role")));
        }
        return toDto(users.save(user));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = users.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (!user.getProducts().isEmpty() || users.countProductsByUserId(id) > 0) {
            throw new IllegalStateException("Cannot delete user with existing products");
        }
        users.delete(user);
    }

    @Override public long countUsers() { return users.count(); }
    @Override public long countProducts(Long userId) { return users.countProductsByUserId(userId); }
}
