package org.example.order.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.address.dto.response.AddressResponse;
import org.example.order.entity.Order;
import org.example.order.entity.OrderStatusHistory;
import org.example.payment.dto.response.PaymentResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class OrderResponse {

    private Long id;
    private String orderNumber;
    private String customerEmail;
    private AddressResponse address;
    private List<OrderItemResponse> items;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private String promotionCode;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;
    private String status;
    private PaymentResponse payment;
    private List<OrderStatusResponse> statusHistory;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static OrderResponse from(Order order, List<OrderStatusHistory> history) {
        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .customerEmail(order.getUser().getEmail())
                .address(AddressResponse.from(order.getAddress()))
                .items(order.getItems().stream().map(OrderItemResponse::from).toList())
                .subtotal(order.getSubtotal())
                .discount(order.getDiscount())
                .promotionCode(order.getPromotionCode())
                .deliveryFee(order.getDeliveryFee())
                .totalAmount(order.getTotalAmount())
                .status(order.getOrderStatus().name())
                .payment(order.getPayment() == null ? null : PaymentResponse.from(order.getPayment()))
                .statusHistory(history.stream().map(OrderStatusResponse::from).toList())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
