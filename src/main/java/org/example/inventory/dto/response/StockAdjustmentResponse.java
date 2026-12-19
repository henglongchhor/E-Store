package org.example.inventory.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.inventory.entity.StockAdjustment;

import java.time.LocalDateTime;

@Getter
@Builder
public class StockAdjustmentResponse {

    private Long id;
    private Long variantId;
    private String sku;
    private String productName;
    private int quantity;
    private String type;
    private String reason;
    private String createdBy;
    private LocalDateTime createdAt;

    public static StockAdjustmentResponse from(StockAdjustment adjustment) {
        return StockAdjustmentResponse.builder()
                .id(adjustment.getId())
                .variantId(adjustment.getVariant().getId())
                .sku(adjustment.getVariant().getSku())
                .productName(adjustment.getVariant().getProduct().getName())
                .quantity(adjustment.getQuantity())
                .type(adjustment.getType().name())
                .reason(adjustment.getReason())
                .createdBy(adjustment.getCreatedBy().getEmail())
                .createdAt(adjustment.getCreatedAt())
                .build();
    }
}
