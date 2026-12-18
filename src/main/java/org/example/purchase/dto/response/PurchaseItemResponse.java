package org.example.purchase.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.purchase.entity.PurchaseItem;

import java.math.BigDecimal;

@Getter
@Builder
public class PurchaseItemResponse {

    private Long variantId;
    private String sku;
    private String productName;
    private int quantity;
    private BigDecimal costPrice;
    private BigDecimal subtotal;

    public static PurchaseItemResponse from(PurchaseItem item) {
        return PurchaseItemResponse.builder()
                .variantId(item.getVariant().getId())
                .sku(item.getVariant().getSku())
                .productName(item.getVariant().getProduct().getName())
                .quantity(item.getQuantity())
                .costPrice(item.getCostPrice())
                .subtotal(item.getSubtotal())
                .build();
    }
}
