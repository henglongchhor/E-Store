package org.example.payment.service;

import org.example.audit.service.AuditLogService;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.order.entity.Order;
import org.example.order.entity.OrderStatus;
import org.example.order.repository.OrderRepository;
import org.example.payment.dto.request.PaymentCreateRequest;
import org.example.payment.entity.Payment;
import org.example.payment.entity.PaymentMethod;
import org.example.payment.entity.PaymentStatus;
import org.example.payment.repository.PaymentRepository;
import org.example.user.entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentServiceImplTest {

    @Test
    void confirmsPendingPaymentAndAuditsResolvedLocalActor() {
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        AuditLogService auditLogService = mock(AuditLogService.class);
        Payment payment = pendingPayment(OrderStatus.CONFIRMED);
        User actor = admin();
        when(orderRepository.findByIdForUpdate(25L)).thenReturn(Optional.of(payment.getOrder()));
        when(paymentRepository.findByOrderIdForUpdate(25L)).thenReturn(Optional.of(payment));
        when(paymentRepository.existsByTransactionId("bank-txn-1")).thenReturn(false);
        when(paymentRepository.save(payment)).thenReturn(payment);

        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setTransactionId(" bank-txn-1 ");
        PaymentServiceImpl service = new PaymentServiceImpl(paymentRepository, orderRepository, auditLogService);

        var response = service.confirmPayment(25L, request, actor);

        assertEquals("PAID", response.getStatus());
        assertEquals("bank-txn-1", response.getTransactionId());
        assertNotNull(response.getPaidAt());
        verify(auditLogService).record("admin@example.com", "PAYMENT_CONFIRMED", "Payment", 9L,
                "Order 25 confirmed");
    }

    @Test
    void rejectsPaymentConfirmationForCancelledOrder() {
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        Payment payment = pendingPayment(OrderStatus.CANCELLED);
        when(orderRepository.findByIdForUpdate(25L)).thenReturn(Optional.of(payment.getOrder()));
        when(paymentRepository.findByOrderIdForUpdate(25L)).thenReturn(Optional.of(payment));
        PaymentServiceImpl service = new PaymentServiceImpl(
                paymentRepository, orderRepository, mock(AuditLogService.class));

        assertThrows(BadRequestException.class,
                () -> service.confirmPayment(25L, request("txn-1"), admin()));
        verify(paymentRepository, never()).save(payment);
    }

    @Test
    void rejectsAlreadyProcessedPayment() {
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        Payment payment = pendingPayment(OrderStatus.CONFIRMED);
        payment.setStatus(PaymentStatus.PAID);
        when(orderRepository.findByIdForUpdate(25L)).thenReturn(Optional.of(payment.getOrder()));
        when(paymentRepository.findByOrderIdForUpdate(25L)).thenReturn(Optional.of(payment));
        PaymentServiceImpl service = new PaymentServiceImpl(
                paymentRepository, orderRepository, mock(AuditLogService.class));

        assertThrows(BadRequestException.class,
                () -> service.confirmPayment(25L, request("txn-1"), admin()));
        verify(paymentRepository, never()).save(payment);
    }

    @Test
    void rejectsDuplicateTransactionIdentifier() {
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        Payment payment = pendingPayment(OrderStatus.CONFIRMED);
        when(orderRepository.findByIdForUpdate(25L)).thenReturn(Optional.of(payment.getOrder()));
        when(paymentRepository.findByOrderIdForUpdate(25L)).thenReturn(Optional.of(payment));
        when(paymentRepository.existsByTransactionId("txn-1")).thenReturn(true);
        PaymentServiceImpl service = new PaymentServiceImpl(
                paymentRepository, orderRepository, mock(AuditLogService.class));

        assertThrows(DuplicateResourceException.class,
                () -> service.confirmPayment(25L, request("txn-1"), admin()));
        verify(paymentRepository, never()).save(payment);
    }

    private Payment pendingPayment(OrderStatus orderStatus) {
        Order order = new Order();
        order.setId(25L);
        order.setOrderStatus(orderStatus);
        Payment payment = new Payment();
        payment.setId(9L);
        payment.setOrder(order);
        payment.setPaymentMethod(PaymentMethod.BANK_QR);
        payment.setAmount(new BigDecimal("45.00"));
        payment.setCurrency("USD");
        payment.setStatus(PaymentStatus.PENDING);
        order.setPayment(payment);
        return payment;
    }

    private PaymentCreateRequest request(String transactionId) {
        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setTransactionId(transactionId);
        return request;
    }

    private User admin() {
        User actor = new User();
        actor.setId(3L);
        actor.setEmail("admin@example.com");
        return actor;
    }
}
