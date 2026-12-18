package org.example.payment.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.order.repository.OrderRepository;
import org.example.order.entity.OrderStatus;
import org.example.payment.dto.request.PaymentCreateRequest;
import org.example.payment.dto.response.PaymentResponse;
import org.example.payment.entity.Payment;
import org.example.payment.entity.PaymentStatus;
import org.example.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional
    public PaymentResponse confirmPayment(Long orderId, PaymentCreateRequest request) {
        String transactionId = request.getTransactionId().trim();
        orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        Payment payment = paymentRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "orderId", orderId));
        if (payment.getOrder().getOrderStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Payment cannot be confirmed for a cancelled order");
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BadRequestException("Only pending payments can be confirmed");
        }
        if (paymentRepository.existsByTransactionId(transactionId)) {
            throw new DuplicateResourceException("Payment", "transactionId", transactionId);
        }
        payment.setTransactionId(transactionId);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        return PaymentResponse.from(paymentRepository.save(payment));
    }
}
