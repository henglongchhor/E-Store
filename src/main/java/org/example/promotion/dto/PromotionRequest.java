package org.example.promotion.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.example.promotion.entity.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class PromotionRequest {
    @NotBlank @Size(max = 50)
    private String code;
    @NotBlank @Size(max = 150)
    private String name;
    @Size(max = 500)
    private String description;
    @NotNull
    private DiscountType discountType;
    @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2)
    private BigDecimal discountValue;
    @PositiveOrZero @Digits(integer = 10, fraction = 2)
    private BigDecimal minimumSpend = BigDecimal.ZERO;
    @Positive @Digits(integer = 10, fraction = 2)
    private BigDecimal maximumDiscount;
    @Positive
    private Integer usageLimit;
    private boolean active;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
}
