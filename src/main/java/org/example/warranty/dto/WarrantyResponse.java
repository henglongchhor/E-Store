package org.example.warranty.dto;

import lombok.Builder;
import lombok.Getter;
import org.example.warranty.entity.Warranty;

import java.time.LocalDate;

@Getter @Builder
public class WarrantyResponse {
    private Long id;
    private Long orderId;
    private Long orderItemId;
    private String productName;
    private int unitNumber;
    private String serialNumber;
    private int warrantyMonths;
    private String status;
    private LocalDate startsAt;
    private LocalDate expiresAt;
    private String claimNote;

    public static WarrantyResponse from(Warranty w) {
        return WarrantyResponse.builder().id(w.getId()).orderId(w.getOrder().getId())
                .orderItemId(w.getOrderItem().getId()).productName(w.getOrderItem().getVariant().getProduct().getName())
                .unitNumber(w.getUnitNumber()).serialNumber(w.getSerialNumber()).warrantyMonths(w.getWarrantyMonths())
                .status(w.getStatus().name()).startsAt(w.getStartsAt()).expiresAt(w.getExpiresAt())
                .claimNote(w.getClaimNote()).build();
    }
}
