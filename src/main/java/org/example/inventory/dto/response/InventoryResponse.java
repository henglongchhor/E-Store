package org.example.inventory.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.inventory.entity.Inventory;

import java.time.LocalDateTime;

@Getter
@Builder
public class InventoryResponse {

    private Long variantId;
    private String sku;
    private String productName;
    private int quantity;
    private int lowStockThreshold;
    private boolean lowStock;
    private LocalDateTime updatedAt;

    public static InventoryResponse from(Inventory inventory) {
        return InventoryResponse.builder()
                .variantId(inventory.getVariant().getId())
                .sku(inventory.getVariant().getSku())
                .productName(inventory.getVariant().getProduct().getName())
                .quantity(inventory.getQuantity())
                .lowStockThreshold(inventory.getLowStockThreshold())
                .lowStock(inventory.getQuantity() <= inventory.getLowStockThreshold())
                .updatedAt(inventory.getUpdatedAt())
                .build();
    }
}
