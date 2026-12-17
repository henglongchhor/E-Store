package org.example.brand.mapper;

import org.example.brand.dto.request.BrandCreateRequest;
import org.example.brand.dto.request.BrandUpdateRequest;
import org.example.brand.dto.response.BrandResponse;
import org.example.brand.entity.Brand;
import org.example.brand.entity.BrandStatus;
import org.springframework.stereotype.Component;

@Component
public class BrandMapper {

    public Brand toEntity(BrandCreateRequest request) {
        return Brand.builder()
                .name(request.getName().trim())
                .description(normalizeText(request.getDescription()))
                .logoUrl(normalizeText(request.getLogoUrl()))
                .status(request.getStatus() != null ? request.getStatus() : BrandStatus.ACTIVE)
                .build();
    }

    public void updateEntity(Brand brand, BrandUpdateRequest request) {
        if (request.getName() != null) {
            brand.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            brand.setDescription(normalizeText(request.getDescription()));
        }
        if (request.getLogoUrl() != null) {
            brand.setLogoUrl(normalizeText(request.getLogoUrl()));
        }
        if (request.getStatus() != null) {
            brand.setStatus(request.getStatus());
        }
    }

    public BrandResponse toResponse(Brand brand) {
        return BrandResponse.fromEntity(brand);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
