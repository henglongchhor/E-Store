package org.example.brand.mapper;

import org.example.brand.dto.request.BrandCreateRequest;
import org.example.brand.dto.request.BrandUpdateRequest;
import org.example.brand.dto.response.BrandResponse;
import org.example.brand.entity.Brand;
import org.example.brand.entity.BrandStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface BrandMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "name", qualifiedByName = "trim")
    @Mapping(target = "description", qualifiedByName = "normalizeText")
    @Mapping(target = "logoUrl", qualifiedByName = "normalizeText")
    @Mapping(target = "status", defaultExpression = "java(org.example.brand.entity.BrandStatus.ACTIVE)")
    Brand toEntity(BrandCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "name", qualifiedByName = "trim")
    @Mapping(target = "description", qualifiedByName = "normalizeText")
    @Mapping(target = "logoUrl", qualifiedByName = "normalizeText")
    void updateEntity(@MappingTarget Brand brand, BrandUpdateRequest request);

    BrandResponse toResponse(Brand brand);

    @Named("trim")
    default String trim(String value) {
        return value == null ? null : value.trim();
    }

    @Named("normalizeText")
    default String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
