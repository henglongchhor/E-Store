package org.example.payment.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.payment.entity.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PaymentResponse {

    private Long id;
    private String paymentMethod;
    private BigDecimal amount;
    private String currency;
    private String transactionId;
    private String qrCode;
    private String status;
    private LocalDateTime paidAt;

    public static PaymentResponse from(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .paymentMethod(payment.getPaymentMethod().name())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .transactionId(payment.getTransactionId())
                .qrCode(payment.getQrCode())
                .status(payment.getStatus().name())
                .paidAt(payment.getPaidAt())
                .build();
    }
}
