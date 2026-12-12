package com.example.vidu3.mapper;

import com.example.vidu3.dto.UserDTO;
import com.example.vidu3.entity.User;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(source = "role.name", target = "roleName")
    @Mapping(target = "productCount", ignore = true)
    UserDTO toDto(User user);

    @Mapping(target = "role", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "avatarUrl", ignore = true)
    @Mapping(target = "avatarPublicId", ignore = true)
    User toEntity(UserDTO dto);
}
