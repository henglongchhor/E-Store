package org.example.category.mapper;

import org.example.category.dto.request.CategoryCreateRequest;
import org.example.category.dto.request.CategoryUpdateRequest;
import org.example.category.dto.response.CategoryResponse;
import org.example.category.entity.Category;
import org.example.category.entity.CategoryStatus;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public Category toEntity(CategoryCreateRequest request) {
        return Category.builder()
                .name(request.getName().trim())
                .description(normalizeText(request.getDescription()))
                .imageUrl(normalizeText(request.getImageUrl()))
                .status(request.getStatus() != null ? request.getStatus() : CategoryStatus.ACTIVE)
                .build();
    }

    public void updateEntity(Category category, CategoryUpdateRequest request) {
        if (request.getName() != null) {
            category.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            category.setDescription(normalizeText(request.getDescription()));
        }
        if (request.getImageUrl() != null) {
            category.setImageUrl(normalizeText(request.getImageUrl()));
        }
        if (request.getStatus() != null) {
            category.setStatus(request.getStatus());
        }
    }

    public CategoryResponse toResponse(Category category) {
        return CategoryResponse.fromEntity(category);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
