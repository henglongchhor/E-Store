package org.example.purchase.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.purchase.entity.Purchase;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class PurchaseResponse {

    private Long id;
    private String purchaseNumber;
    private String supplierName;
    private String status;
    private BigDecimal totalAmount;
    private String createdBy;
    private LocalDateTime createdAt;
    private List<PurchaseItemResponse> items;

    public static PurchaseResponse from(Purchase purchase) {
        return PurchaseResponse.builder()
                .id(purchase.getId())
                .purchaseNumber(purchase.getPurchaseNumber())
                .supplierName(purchase.getSupplier().getName())
                .status(purchase.getStatus().name())
                .totalAmount(purchase.getTotalAmount())
                .createdBy(purchase.getCreatedBy().getEmail())
                .createdAt(purchase.getCreatedAt())
                .items(purchase.getItems().stream().map(PurchaseItemResponse::from).toList())
                .build();
    }
}
