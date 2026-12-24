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
}
