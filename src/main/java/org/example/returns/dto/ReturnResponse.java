package org.example.returns.dto;

import lombok.Builder;
import lombok.Getter;
import org.example.returns.entity.Return;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Builder
public class ReturnResponse {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private String customerEmail;
    private String status;
    private BigDecimal refundAmount;
    private String requestReason;
    private String staffNote;
    private LocalDateTime createdAt;
    private LocalDateTime refundPaidAt;
    private List<Item> items;

    @Getter @Builder
    public static class Item {
        private Long orderItemId;
        private String sku;
        private int quantity;
        private BigDecimal refundAmount;
    }

    public static ReturnResponse from(Return r) {
        return ReturnResponse.builder().id(r.getId()).orderId(r.getOrder().getId())
                .orderNumber(r.getOrder().getOrderNumber()).customerEmail(r.getUser().getEmail())
                .status(r.getStatus().name()).refundAmount(r.getRefundAmount())
                .requestReason(r.getRequestReason()).staffNote(r.getStaffNote()).createdAt(r.getCreatedAt())
                .refundPaidAt(r.getRefundPaidAt()).items(r.getItems().stream().map(i -> Item.builder()
                        .orderItemId(i.getOrderItem().getId()).sku(i.getOrderItem().getVariant().getSku())
                        .quantity(i.getQuantity()).refundAmount(i.getRefundAmount()).build()).toList()).build();
    }
}
