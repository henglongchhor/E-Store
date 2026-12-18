package org.example.category.mapper;

import org.example.category.dto.request.CategoryCreateRequest;
import org.example.category.dto.request.CategoryUpdateRequest;
import org.example.category.dto.response.CategoryResponse;
import org.example.category.entity.Category;
import org.example.category.entity.CategoryStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface CategoryMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "name", qualifiedByName = "trim")
    @Mapping(target = "description", qualifiedByName = "normalizeText")
    @Mapping(target = "imageUrl", qualifiedByName = "normalizeText")
    @Mapping(target = "status", defaultExpression = "java(org.example.category.entity.CategoryStatus.ACTIVE)")
    Category toEntity(CategoryCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "name", qualifiedByName = "trim")
    @Mapping(target = "description", qualifiedByName = "normalizeText")
    @Mapping(target = "imageUrl", qualifiedByName = "normalizeText")
    void updateEntity(@MappingTarget Category category, CategoryUpdateRequest request);

    CategoryResponse toResponse(Category category);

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
