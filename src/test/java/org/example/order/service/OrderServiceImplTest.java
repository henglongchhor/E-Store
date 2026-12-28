package org.example.order.service;

import org.example.address.entity.Address;
import org.example.address.repository.AddressRepository;
import org.example.cart.entity.Cart;
import org.example.cart.entity.CartItem;
import org.example.cart.repository.CartRepository;
import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.order.dto.request.OrderCreateRequest;
import org.example.order.dto.request.OrderStatusUpdateRequest;
import org.example.order.dto.response.OrderResponse;
import org.example.order.entity.Order;
import org.example.order.entity.OrderStatus;
import org.example.order.repository.OrderRepository;
import org.example.order.repository.OrderStatusHistoryRepository;
import org.example.payment.entity.PaymentMethod;
import org.example.product.entity.Product;
import org.example.product.entity.ProductStatus;
import org.example.product.entity.ProductVariant;
import org.example.user.entity.User;
import org.example.promotion.service.PromotionService;
import org.example.warranty.service.WarrantyService;
import org.example.notification.service.NotificationService;
import org.example.audit.service.AuditLogService;
import org.example.common.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceImplTest {

    @Test
    void checkoutReservesStockCreatesOrderAndEmptiesCart() {
        OrderRepository orderRepository = mock(OrderRepository.class);
        OrderStatusHistoryRepository historyRepository = mock(OrderStatusHistoryRepository.class);
        CartRepository cartRepository = mock(CartRepository.class);
        AddressRepository addressRepository = mock(AddressRepository.class);
        InventoryRepository inventoryRepository = mock(InventoryRepository.class);
        StockAdjustmentRepository adjustmentRepository = mock(StockAdjustmentRepository.class);
        PromotionService promotionService = mock(PromotionService.class);
        WarrantyService warrantyService = mock(WarrantyService.class);
        NotificationService notificationService = mock(NotificationService.class);
        AuditLogService auditLogService = mock(AuditLogService.class);

        User user = new User();
        user.setId(7L);
        user.setEmail("customer@example.com");
        user.setKeycloakId("keycloak-subject");
        Address address = new Address();
        address.setId(3L);
        Product product = new Product();
        product.setName("Phone");
        product.setCostPrice(new BigDecimal("7.00"));
        product.setStatus(ProductStatus.ACTIVE);
        ProductVariant variant = new ProductVariant();
        variant.setId(9L);
        variant.setSku("PHONE-BLACK");
        variant.setProduct(product);
        variant.setPrice(new BigDecimal("10.00"));
        variant.setStatus(ProductStatus.ACTIVE);
        Cart cart = new Cart();
        cart.setId(12L);
        cart.setUser(user);
        CartItem item = new CartItem();
        item.setVariant(variant);
        item.setQuantity(2);
        cart.addItem(item);
        Inventory inventory = new Inventory();
        inventory.setVariant(variant);
        inventory.setQuantity(5);

        when(addressRepository.findByIdAndUserId(3L, 7L))
                .thenReturn(Optional.of(address));
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(inventoryRepository.findByVariantIdForUpdate(9L)).thenReturn(Optional.of(inventory));
        when(promotionService.discountFor("save", new BigDecimal("20.00")))
                .thenReturn(new BigDecimal("3.00"));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(25L);
            return order;
        });
        when(historyRepository.findByOrderIdOrderByCreatedAtAsc(25L)).thenReturn(List.of());
        when(cartRepository.save(cart)).thenReturn(cart);

        OrderCreateRequest request = new OrderCreateRequest();
        request.setAddressId(3L);
        request.setPaymentMethod(PaymentMethod.CASH_ON_DELIVERY);
        request.setPromotionCode("save");
        OrderServiceImpl service = new OrderServiceImpl(
                orderRepository, historyRepository, cartRepository, addressRepository,
                inventoryRepository, adjustmentRepository, promotionService, warrantyService,
                notificationService, auditLogService);

        OrderResponse response = service.checkout(user, request);

        assertEquals(OrderStatus.PENDING.name(), response.getStatus());
        assertEquals(new BigDecimal("17.00"), response.getTotalAmount());
        assertEquals(new BigDecimal("3.00"), response.getDiscount());
        assertEquals("SAVE", response.getPromotionCode());
        assertEquals(3, inventory.getQuantity());
        assertEquals(0, cart.getItems().size());
        verify(adjustmentRepository).save(any());
        verify(cartRepository).save(cart);
        verify(auditLogService).record(
                "customer@example.com", "ORDER_CREATED", "Order", 25L, response.getOrderNumber());
    }

    @Test
    void statusUpdatesFollowNewLifecycle() {
        OrderStatusFixture fixture = statusFixture(OrderStatus.CONFIRMED);

        assertEquals("PREPARING", update(fixture, OrderStatus.PREPARING).getStatus());
        assertEquals("SHIPPING", update(fixture, OrderStatus.SHIPPING).getStatus());
        assertEquals("DELIVERED", update(fixture, OrderStatus.DELIVERED).getStatus());
        verify(fixture.warrantyService).activateForOrder(25L);
    }

    @Test
    void legacyInProgressOrdersCanFinishWithLegacyOrNewShippingStatus() {
        OrderStatusFixture fixture = statusFixture(OrderStatus.PROCESSING);

        assertEquals("SHIPPED", update(fixture, OrderStatus.SHIPPED).getStatus());
        assertEquals("DELIVERED", update(fixture, OrderStatus.DELIVERED).getStatus());
    }

    @Test
    void statusUpdatesRejectSkippingRequiredStages() {
        OrderStatusFixture fixture = statusFixture(OrderStatus.CONFIRMED);

        assertThrows(BadRequestException.class, () -> update(fixture, OrderStatus.SHIPPING));
        assertEquals(OrderStatus.CONFIRMED, fixture.order.getOrderStatus());
    }

    @Test
    void cancellingOrderVoidsPendingWarranties() {
        OrderStatusFixture fixture = statusFixture(OrderStatus.PENDING);

        var response = update(fixture, OrderStatus.CANCELLED);

        assertEquals("CANCELLED", response.getStatus());
        verify(fixture.warrantyService).voidForOrder(25L);
    }

    private OrderResponse update(OrderStatusFixture fixture, OrderStatus status) {
        OrderStatusUpdateRequest request = new OrderStatusUpdateRequest();
        request.setStatus(status);
        return fixture.service.updateStatus(25L, fixture.actor, request);
    }

    private OrderStatusFixture statusFixture(OrderStatus currentStatus) {
        OrderRepository orderRepository = mock(OrderRepository.class);
        OrderStatusHistoryRepository historyRepository = mock(OrderStatusHistoryRepository.class);
        InventoryRepository inventoryRepository = mock(InventoryRepository.class);
        StockAdjustmentRepository adjustmentRepository = mock(StockAdjustmentRepository.class);
        PromotionService promotionService = mock(PromotionService.class);
        WarrantyService warrantyService = mock(WarrantyService.class);
        NotificationService notificationService = mock(NotificationService.class);
        AuditLogService auditLogService = mock(AuditLogService.class);

        User customer = new User();
        customer.setId(7L);
        customer.setEmail("customer@example.com");
        User actor = new User();
        actor.setId(8L);
        actor.setEmail("admin@example.com");

        Order order = new Order();
        order.setId(25L);
        order.setUser(customer);
        order.setAddress(new Address());
        order.setOrderNumber("ES-TEST");
        order.setOrderStatus(currentStatus);
        when(orderRepository.findByIdForUpdate(25L)).thenReturn(Optional.of(order));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(historyRepository.findByOrderIdOrderByCreatedAtAsc(25L)).thenReturn(List.of());

        OrderServiceImpl service = new OrderServiceImpl(
                orderRepository, historyRepository, mock(CartRepository.class), mock(AddressRepository.class),
                inventoryRepository, adjustmentRepository, promotionService, warrantyService,
                notificationService, auditLogService);
        return new OrderStatusFixture(service, order, actor, warrantyService);
    }

    private record OrderStatusFixture(
            OrderServiceImpl service,
            Order order,
            User actor,
            WarrantyService warrantyService) {
    }
}
