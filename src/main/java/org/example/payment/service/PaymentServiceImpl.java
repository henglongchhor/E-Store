package org.example.payment.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.audit.service.AuditLogService;
import org.example.order.repository.OrderRepository;
import org.example.order.entity.OrderStatus;
import org.example.payment.dto.request.PaymentCreateRequest;
import org.example.payment.dto.response.PaymentResponse;
import org.example.payment.entity.Payment;
import org.example.payment.entity.PaymentStatus;
import org.example.payment.repository.PaymentRepository;
import org.example.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public PaymentResponse confirmPayment(Long orderId, PaymentCreateRequest request, User actor) {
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
        Payment saved = paymentRepository.save(payment);
        auditLogService.record(actor.getEmail(), "PAYMENT_CONFIRMED", "Payment", saved.getId(),
                "Order " + orderId + " confirmed");
        return PaymentResponse.from(saved);
    }
}
