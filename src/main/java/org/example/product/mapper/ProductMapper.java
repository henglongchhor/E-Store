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
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface ProductMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category")
    @Mapping(target = "brand", source = "brand")
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "description", source = "request.description", qualifiedByName = "normalizeText")
    @Mapping(target = "sku", source = "request.sku", qualifiedByName = "trim")
    @Mapping(target = "costPrice", source = "request.costPrice")
    @Mapping(target = "price", source = "request.price")
    @Mapping(target = "warrantyMonths", source = "request.warrantyMonths", defaultExpression = "java(0)")
    @Mapping(target = "status", source = "request.status", defaultExpression = "java(org.example.product.entity.ProductStatus.ACTIVE)")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "variants", ignore = true)
    Product toEntity(ProductCreateRequest request, Category category, Brand brand);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "brand", source = "brand", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "description", source = "request.description", qualifiedByName = "normalizeText")
    @Mapping(target = "sku", source = "request.sku", qualifiedByName = "trim")
    @Mapping(target = "costPrice", source = "request.costPrice")
    @Mapping(target = "price", source = "request.price")
    @Mapping(target = "warrantyMonths", source = "request.warrantyMonths")
    @Mapping(target = "status", source = "request.status")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "variants", ignore = true)
    void updateEntity(@MappingTarget Product product, ProductUpdateRequest request,
                      Category category, Brand brand);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", source = "product")
    @Mapping(target = "imageUrl", qualifiedByName = "trim")
    @Mapping(target = "isPrimary", expression = "java(Boolean.TRUE.equals(request.getIsPrimary()))")
    @Mapping(target = "createdAt", ignore = true)
    ProductImage toImageEntity(ProductImageCreateRequest request, Product product);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "imageUrl", qualifiedByName = "trim")
    @Mapping(target = "createdAt", ignore = true)
    void updateImageEntity(@MappingTarget ProductImage image, ProductImageUpdateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", source = "product")
    @Mapping(target = "sku", source = "request.sku", qualifiedByName = "trim")
    @Mapping(target = "color", source = "request.color", qualifiedByName = "normalizeText")
    @Mapping(target = "storage", source = "request.storage", qualifiedByName = "normalizeText")
    @Mapping(target = "price", source = "request.price")
    @Mapping(target = "status", source = "request.status", defaultExpression = "java(org.example.product.entity.ProductStatus.ACTIVE)")
    ProductVariant toVariantEntity(ProductVariantCreateRequest request, Product product);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "sku", qualifiedByName = "trim")
    @Mapping(target = "color", qualifiedByName = "normalizeText")
    @Mapping(target = "storage", qualifiedByName = "normalizeText")
    void updateVariantEntity(@MappingTarget ProductVariant variant, ProductVariantUpdateRequest request);

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "brandId", source = "brand.id")
    @Mapping(target = "brandName", source = "brand.name")
    ProductResponse toResponse(Product product);

    @Mapping(target = "productId", source = "product.id")
    ProductImageResponse toImageResponse(ProductImage image);

    @Mapping(target = "productId", source = "product.id")
    ProductVariantResponse toVariantResponse(ProductVariant variant);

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
