package com.example.vidu3.mapper;

import com.example.vidu3.dto.ProductDTO;
import com.example.vidu3.entity.Product;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface ProductMapper {
    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.username", target = "username")
    @Mapping(target = "image", ignore = true)
    ProductDTO toDto(Product product);

    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "imageUrl", ignore = true)
    @Mapping(target = "id", ignore = true)
    Product toEntity(ProductDTO dto);
}
