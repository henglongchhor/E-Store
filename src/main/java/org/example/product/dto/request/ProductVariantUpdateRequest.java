package org.example.product.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.product.entity.ProductStatus;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariantUpdateRequest {

    @Size(max = 100, message = "Variant SKU must not exceed 100 characters")
    private String sku;

    @Size(max = 50, message = "Color must not exceed 50 characters")
    private String color;

    @Size(max = 50, message = "Storage must not exceed 50 characters")
    private String storage;

    @DecimalMin(value = "0.01", inclusive = true, message = "Variant price must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Variant price must have at most 10 integer digits and 2 decimal places")
    private BigDecimal price;

    private ProductStatus status;
}
