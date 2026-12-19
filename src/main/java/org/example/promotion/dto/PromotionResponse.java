package org.example.promotion.dto;

import lombok.Builder;
import lombok.Getter;
import org.example.promotion.entity.Promotion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PromotionResponse {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String discountType;
    private BigDecimal discountValue;
    private BigDecimal minimumSpend;
    private BigDecimal maximumDiscount;
    private Integer usageLimit;
    private int usageCount;
    private boolean active;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;

    public static PromotionResponse from(Promotion p) {
        return PromotionResponse.builder().id(p.getId()).code(p.getCode()).name(p.getName())
                .description(p.getDescription()).discountType(p.getDiscountType().name())
                .discountValue(p.getDiscountValue()).minimumSpend(p.getMinimumSpend())
                .maximumDiscount(p.getMaximumDiscount()).usageLimit(p.getUsageLimit())
                .usageCount(p.getUsageCount()).active(p.isActive()).startsAt(p.getStartsAt())
                .endsAt(p.getEndsAt()).build();
    }
}
