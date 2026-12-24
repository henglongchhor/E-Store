package org.example.order.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.order.entity.OrderStatusHistory;

import java.time.LocalDateTime;

@Getter
@Builder
public class OrderStatusResponse {

    private String status;
    private String note;
    private LocalDateTime createdAt;

    public static OrderStatusResponse from(OrderStatusHistory history) {
        return OrderStatusResponse.builder()
                .status(history.getStatus())
                .note(history.getNote())
                .createdAt(history.getCreatedAt())
                .build();
    }
}
