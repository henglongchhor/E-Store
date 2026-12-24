package org.example.payment.service;

import org.example.payment.dto.request.PaymentCreateRequest;
import org.example.payment.dto.response.PaymentResponse;
import org.example.user.entity.User;

public interface PaymentService {
    PaymentResponse confirmPayment(Long orderId, PaymentCreateRequest request, User actor);
}
