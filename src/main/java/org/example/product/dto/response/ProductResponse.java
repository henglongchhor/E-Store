package org.example.product.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.product.entity.Product;
import org.example.product.entity.ProductStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductResponse {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private Long brandId;
    private String brandName;
    private String name;
    private String description;
    private String sku;
    private BigDecimal costPrice;
    private BigDecimal price;
    private Integer warrantyMonths;
    private ProductStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ProductImageResponse> images;
    private List<ProductVariantResponse> variants;

    public static ProductResponse fromEntity(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .categoryId(product.getCategory().getId())
                .categoryName(product.getCategory().getName())
                .brandId(product.getBrand().getId())
                .brandName(product.getBrand().getName())
                .name(product.getName())
                .description(product.getDescription())
                .sku(product.getSku())
                .costPrice(product.getCostPrice())
                .price(product.getPrice())
                .warrantyMonths(product.getWarrantyMonths())
                .status(product.getStatus())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .images(product.getImages().stream()
                        .map(ProductImageResponse::fromEntity)
                        .toList())
                .variants(product.getVariants().stream()
                        .map(ProductVariantResponse::fromEntity)
                        .toList())
                .build();
    }
}
