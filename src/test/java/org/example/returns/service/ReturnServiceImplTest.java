package org.example.returns.service;

import org.example.audit.service.AuditLogService;
import org.example.common.exception.BadRequestException;
import org.example.notification.service.NotificationService;
import org.example.order.entity.Order;
import org.example.order.entity.OrderStatus;
import org.example.order.repository.OrderRepository;
import org.example.returns.dto.ReturnCreateRequest;
import org.example.returns.dto.ReturnDecisionRequest;
import org.example.returns.entity.Return;
import org.example.returns.entity.ReturnStatus;
import org.example.returns.repository.ReturnItemRepository;
import org.example.returns.repository.ReturnRepository;
import org.example.user.entity.User;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReturnServiceImplTest {
    @Test
    void returnMustBelongToDeliveredOrder() {
        OrderRepository orderRepository = mock(OrderRepository.class);
        ReturnServiceImpl service = new ReturnServiceImpl(mock(ReturnRepository.class),
                mock(ReturnItemRepository.class), orderRepository,
                mock(NotificationService.class), mock(AuditLogService.class));
        Order order = new Order();
        order.setOrderStatus(OrderStatus.PROCESSING);
        when(orderRepository.findByIdAndUserEmailIgnoreCaseForUpdate(1L, "buyer@example.com"))
                .thenReturn(Optional.of(order));
        ReturnCreateRequest request = new ReturnCreateRequest();
        request.setOrderId(1L);

        assertThrows(BadRequestException.class, () -> service.create("buyer@example.com", request));
    }

    @Test
    void approvedReturnCanBeManuallyMarkedRefunded() {
        ReturnRepository repository = mock(ReturnRepository.class);
        NotificationService notifications = mock(NotificationService.class);
        AuditLogService audit = mock(AuditLogService.class);
        ReturnServiceImpl service = new ReturnServiceImpl(repository, mock(ReturnItemRepository.class),
                mock(OrderRepository.class), notifications, audit);
        User user = new User();
        user.setId(8L);
        user.setEmail("buyer@example.com");
        Order order = new Order();
        order.setId(1L);
        order.setOrderNumber("ES-1");
        Return ret = new Return();
        ret.setId(2L);
        ret.setUser(user);
        ret.setOrder(order);
        ret.setStatus(ReturnStatus.APPROVED);
        when(repository.findByIdForUpdate(2L)).thenReturn(Optional.of(ret));
        when(repository.saveAndFlush(any(Return.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ReturnDecisionRequest note = new ReturnDecisionRequest();
        note.setNote("Paid at store");

        var response = service.markRefundPaid("staff@example.com", 2L, note);

        assertEquals(ReturnStatus.REFUNDED.name(), response.getStatus());
        assertNotNull(response.getRefundPaidAt());
        verify(audit).record("staff@example.com", "REFUND_MARKED_PAID", "Return", 2L, "Paid at store");
        verify(notifications).notifyUser(8L, "Refund marked as paid",
                "The refund for return request 2 has been manually marked paid.");
    }
}
