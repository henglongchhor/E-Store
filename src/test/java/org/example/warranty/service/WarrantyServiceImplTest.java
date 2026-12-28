package org.example.warranty.service;

import org.example.audit.service.AuditLogService;
import org.example.notification.service.NotificationService;
import org.example.order.entity.Order;
import org.example.order.entity.OrderItem;
import org.example.order.repository.OrderRepository;
import org.example.product.entity.Product;
import org.example.product.entity.ProductVariant;
import org.example.user.entity.User;
import org.example.warranty.entity.Warranty;
import org.example.warranty.entity.WarrantyStatus;
import org.example.warranty.repository.WarrantyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WarrantyServiceImplTest {
    @Test
    void listingWarrantiesIsScopedByLocalUserId() {
        WarrantyRepository repository = mock(WarrantyRepository.class);
        WarrantyServiceImpl service = new WarrantyServiceImpl(repository, mock(OrderRepository.class),
                mock(NotificationService.class), mock(AuditLogService.class));
        User user = new User();
        user.setId(41L);
        when(repository.findByUserId(41L, Pageable.unpaged()))
                .thenReturn(org.springframework.data.domain.Page.empty());

        service.getMine(user, Pageable.unpaged());

        verify(repository).findByUserId(41L, Pageable.unpaged());
    }

    @Test
    void createsOneWarrantyRecordForEachSoldUnit() {
        WarrantyRepository warrantyRepository = mock(WarrantyRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        WarrantyServiceImpl service = new WarrantyServiceImpl(warrantyRepository, orderRepository,
                mock(NotificationService.class), mock(AuditLogService.class));

        Product product = new Product();
        product.setName("Device");
        product.setWarrantyMonths(12);
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        OrderItem item = new OrderItem();
        item.setQuantity(2);
        item.setVariant(variant);
        Order order = new Order();
        order.setId(41L);
        order.setUser(new User());
        order.setItems(List.of(item));
        when(orderRepository.findWithDetailsById(41L)).thenReturn(Optional.of(order));

        service.createForOrder(41L);

        var records = org.mockito.ArgumentCaptor.forClass(Warranty.class);
        verify(warrantyRepository, times(2)).save(records.capture());
        assertEquals(List.of(1, 2), records.getAllValues().stream().map(Warranty::getUnitNumber).toList());
        assertEquals(List.of(WarrantyStatus.PENDING, WarrantyStatus.PENDING),
                records.getAllValues().stream().map(Warranty::getStatus).toList());
    }

    @Test
    void voidForOrderMarksPendingWarrantiesVoid() {
        WarrantyRepository warrantyRepository = mock(WarrantyRepository.class);
        WarrantyServiceImpl service = new WarrantyServiceImpl(warrantyRepository, mock(OrderRepository.class),
                mock(NotificationService.class), mock(AuditLogService.class));

        Warranty pending = new Warranty();
        pending.setStatus(WarrantyStatus.PENDING);
        Warranty active = new Warranty();
        active.setStatus(WarrantyStatus.ACTIVE);
        when(warrantyRepository.findByOrderId(41L)).thenReturn(List.of(pending, active));

        service.voidForOrder(41L);

        assertEquals(WarrantyStatus.VOID, pending.getStatus());
        assertEquals(WarrantyStatus.ACTIVE, active.getStatus());
    }

    @Test
    void decideClaimCapsCombinedNoteAt500Characters() {
        WarrantyRepository warrantyRepository = mock(WarrantyRepository.class);
        WarrantyServiceImpl service = new WarrantyServiceImpl(warrantyRepository, mock(OrderRepository.class),
                mock(NotificationService.class), mock(AuditLogService.class));

        User customer = new User();
        customer.setId(5L);
        User staff = new User();
        staff.setEmail("staff@example.com");
        Warranty warranty = new Warranty();
        warranty.setId(12L);
        warranty.setUser(customer);
        warranty.setSerialNumber("SN-123");
        warranty.setStatus(WarrantyStatus.CLAIM_REQUESTED);
        warranty.setClaimNote("A".repeat(450));
        org.example.order.entity.Order order = new org.example.order.entity.Order();
        order.setId(1L);
        order.setOrderNumber("ES-1");
        warranty.setOrder(order);
        org.example.order.entity.OrderItem orderItem = new org.example.order.entity.OrderItem();
        orderItem.setId(2L);
        Product product = new Product();
        product.setName("Phone");
        ProductVariant variant = new ProductVariant();
        variant.setSku("SKU-1");
        variant.setProduct(product);
        orderItem.setVariant(variant);
        warranty.setOrderItem(orderItem);

        when(warrantyRepository.findById(12L)).thenReturn(Optional.of(warranty));
        when(warrantyRepository.saveAndFlush(any(Warranty.class))).thenAnswer(inv -> inv.getArgument(0));

        org.example.warranty.dto.WarrantyClaimRequest request = new org.example.warranty.dto.WarrantyClaimRequest();
        request.setNote("B".repeat(200));

        var result = service.decideClaim(staff, 12L, true, request);

        assertEquals(500, result.getClaimNote().length());
        assertEquals("CLAIM_APPROVED", result.getStatus());
    }
}
