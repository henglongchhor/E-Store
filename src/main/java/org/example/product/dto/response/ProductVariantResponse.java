package org.example.product.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.product.entity.ProductStatus;
import org.example.product.entity.ProductVariant;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariantResponse {

    private Long id;
    private Long productId;
    private String sku;
    private String color;
    private String storage;
    private BigDecimal price;
    private ProductStatus status;

    public static ProductVariantResponse fromEntity(ProductVariant variant) {
        return ProductVariantResponse.builder()
                .id(variant.getId())
                .productId(variant.getProduct().getId())
                .sku(variant.getSku())
                .color(variant.getColor())
                .storage(variant.getStorage())
                .price(variant.getPrice())
                .status(variant.getStatus())
                .build();
    }
}
