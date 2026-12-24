package org.example.supplier.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.supplier.entity.Supplier;

import java.time.LocalDateTime;

@Getter
@Builder
public class SupplierResponse {

    private Long id;
    private String name;
    private String phone;
    private String email;
    private String address;
    private String status;
    private LocalDateTime createdAt;

    public static SupplierResponse from(Supplier supplier) {
        return SupplierResponse.builder()
                .id(supplier.getId())
                .name(supplier.getName())
                .phone(supplier.getPhone())
                .email(supplier.getEmail())
                .address(supplier.getAddress())
                .status(supplier.getStatus().name())
                .createdAt(supplier.getCreatedAt())
                .build();
    }
}
