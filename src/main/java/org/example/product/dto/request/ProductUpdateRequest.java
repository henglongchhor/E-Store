package org.example.product.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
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
public class ProductUpdateRequest {

    @Positive(message = "Category id must be positive")
    private Long categoryId;

    @Positive(message = "Brand id must be positive")
    private Long brandId;

    @Size(max = 200, message = "Product name must not exceed 200 characters")
    private String name;

    private String description;

    @Size(max = 100, message = "Product SKU must not exceed 100 characters")
    private String sku;

    @DecimalMin(value = "0.00", inclusive = true, message = "Cost price must be 0 or greater")
    @Digits(integer = 10, fraction = 2, message = "Cost price must have at most 10 integer digits and 2 decimal places")
    private BigDecimal costPrice;

    @DecimalMin(value = "0.01", inclusive = true, message = "Price must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Price must have at most 10 integer digits and 2 decimal places")
    private BigDecimal price;

    @Min(value = 0, message = "Warranty months must be 0 or greater")
    private Integer warrantyMonths;

    private ProductStatus status;
}
