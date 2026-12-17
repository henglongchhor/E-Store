package org.example.product.mapper;

import org.example.brand.entity.Brand;
import org.example.category.entity.Category;
import org.example.product.dto.request.ProductCreateRequest;
import org.example.product.dto.request.ProductImageCreateRequest;
import org.example.product.dto.request.ProductImageUpdateRequest;
import org.example.product.dto.request.ProductUpdateRequest;
import org.example.product.dto.request.ProductVariantCreateRequest;
import org.example.product.dto.request.ProductVariantUpdateRequest;
import org.example.product.dto.response.ProductImageResponse;
import org.example.product.dto.response.ProductResponse;
import org.example.product.dto.response.ProductVariantResponse;
import org.example.product.entity.Product;
import org.example.product.entity.ProductImage;
import org.example.product.entity.ProductStatus;
import org.example.product.entity.ProductVariant;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toEntity(ProductCreateRequest request, Category category, Brand brand) {
        return Product.builder()
                .category(category)
                .brand(brand)
                .name(request.getName().trim())
                .description(normalizeText(request.getDescription()))
                .sku(request.getSku().trim())
                .costPrice(request.getCostPrice())
                .price(request.getPrice())
                .warrantyMonths(request.getWarrantyMonths() != null ? request.getWarrantyMonths() : 0)
                .status(request.getStatus() != null ? request.getStatus() : ProductStatus.ACTIVE)
                .build();
    }

    public void updateEntity(Product product, ProductUpdateRequest request, Category category, Brand brand) {
        if (category != null) {
            product.setCategory(category);
        }
        if (brand != null) {
            product.setBrand(brand);
        }
        if (request.getName() != null) {
            product.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            product.setDescription(normalizeText(request.getDescription()));
        }
        if (request.getSku() != null) {
            product.setSku(request.getSku().trim());
        }
        if (request.getCostPrice() != null) {
            product.setCostPrice(request.getCostPrice());
        }
        if (request.getPrice() != null) {
            product.setPrice(request.getPrice());
        }
        if (request.getWarrantyMonths() != null) {
            product.setWarrantyMonths(request.getWarrantyMonths());
        }
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }
    }

    public ProductImage toImageEntity(ProductImageCreateRequest request, Product product) {
        return ProductImage.builder()
                .product(product)
                .imageUrl(request.getImageUrl().trim())
                .isPrimary(Boolean.TRUE.equals(request.getIsPrimary()))
                .build();
    }

    public void updateImageEntity(ProductImage image, ProductImageUpdateRequest request) {
        if (request.getImageUrl() != null) {
            image.setImageUrl(request.getImageUrl().trim());
        }
        if (request.getIsPrimary() != null) {
            image.setIsPrimary(request.getIsPrimary());
        }
    }

    public ProductVariant toVariantEntity(ProductVariantCreateRequest request, Product product) {
        return ProductVariant.builder()
                .product(product)
                .sku(request.getSku().trim())
                .color(normalizeText(request.getColor()))
                .storage(normalizeText(request.getStorage()))
                .price(request.getPrice())
                .status(request.getStatus() != null ? request.getStatus() : ProductStatus.ACTIVE)
                .build();
    }

    public void updateVariantEntity(ProductVariant variant, ProductVariantUpdateRequest request) {
        if (request.getSku() != null) {
            variant.setSku(request.getSku().trim());
        }
        if (request.getColor() != null) {
            variant.setColor(normalizeText(request.getColor()));
        }
        if (request.getStorage() != null) {
            variant.setStorage(normalizeText(request.getStorage()));
        }
        if (request.getPrice() != null) {
            variant.setPrice(request.getPrice());
        }
        if (request.getStatus() != null) {
            variant.setStatus(request.getStatus());
        }
    }

    public ProductResponse toResponse(Product product) {
        return ProductResponse.fromEntity(product);
    }

    public ProductImageResponse toImageResponse(ProductImage image) {
        return ProductImageResponse.fromEntity(image);
    }

    public ProductVariantResponse toVariantResponse(ProductVariant variant) {
        return ProductVariantResponse.fromEntity(variant);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
