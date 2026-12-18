package org.example.payment.service;

import org.example.payment.dto.request.PaymentCreateRequest;
import org.example.payment.dto.response.PaymentResponse;

public interface PaymentService {
    PaymentResponse confirmPayment(Long orderId, PaymentCreateRequest request);
}
