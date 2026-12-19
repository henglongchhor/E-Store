package org.example.order.service;

import lombok.RequiredArgsConstructor;
import org.example.audit.service.AuditLogService;
import org.example.address.entity.Address;
import org.example.address.repository.AddressRepository;
import org.example.cart.entity.Cart;
import org.example.cart.entity.CartItem;
import org.example.cart.repository.CartRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.inventory.entity.Inventory;
import org.example.inventory.entity.StockAdjustment;
import org.example.inventory.entity.StockAdjustmentType;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.order.dto.request.OrderCreateRequest;
import org.example.order.dto.request.OrderStatusUpdateRequest;
import org.example.order.dto.response.OrderResponse;
import org.example.order.entity.Order;
import org.example.order.entity.OrderItem;
import org.example.order.entity.OrderStatus;
import org.example.order.entity.OrderStatusHistory;
import org.example.order.repository.OrderRepository;
import org.example.order.repository.OrderStatusHistoryRepository;
import org.example.payment.entity.Payment;
import org.example.payment.entity.PaymentMethod;
import org.example.payment.entity.PaymentStatus;
import org.example.notification.service.NotificationService;
import org.example.promotion.service.PromotionService;
import org.example.product.entity.ProductStatus;
import org.example.product.entity.ProductVariant;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.example.warranty.service.WarrantyService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final InventoryRepository inventoryRepository;
    private final StockAdjustmentRepository adjustmentRepository;
    private final UserRepository userRepository;
    private final PromotionService promotionService;
    private final WarrantyService warrantyService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Value("${estore.payment.qr-code-url:}")
    private String qrCodeUrl;

    @Override
    @Transactional
    public OrderResponse checkout(String email, OrderCreateRequest request) {
        if (request.getPaymentMethod() == PaymentMethod.BANK_QR
                && (qrCodeUrl == null || qrCodeUrl.isBlank())) {
            throw new BadRequestException("QR payment is not configured for this store");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        Address address = addressRepository.findByIdAndUserEmailIgnoreCase(request.getAddressId(), email)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", request.getAddressId()));
        Cart cart = cartRepository.findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new BadRequestException("Your cart is empty"));
        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Your cart is empty");
        }

        List<CartItem> cartItems = cart.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getVariant().getId()))
                .toList();
        Order order = new Order();
        order.setOrderNumber("ES-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 12).toUpperCase(Locale.ROOT));
        order.setUser(user);
        order.setAddress(address);
        order.setOrderStatus(OrderStatus.PENDING);
        order.setDiscount(BigDecimal.ZERO);
        order.setDeliveryFee(BigDecimal.ZERO);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            ProductVariant variant = cartItem.getVariant();
            if (variant.getStatus() != ProductStatus.ACTIVE
                    || variant.getProduct().getStatus() != ProductStatus.ACTIVE) {
                throw new BadRequestException("Product variant " + variant.getSku() + " is not available");
            }
            Inventory inventory = inventoryRepository.findByVariantIdForUpdate(variant.getId())
                    .orElseThrow(() -> new BadRequestException(
                            "No inventory is configured for product variant " + variant.getSku()));
            if (inventory.getQuantity() < cartItem.getQuantity()) {
                throw new BadRequestException("Insufficient stock for product variant " + variant.getSku());
            }
            inventory.setQuantity(inventory.getQuantity() - cartItem.getQuantity());

            BigDecimal lineSubtotal = variant.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            subtotal = subtotal.add(lineSubtotal);
            if (subtotal.precision() > 12) {
                throw new BadRequestException("Order total exceeds the supported amount");
            }
            OrderItem orderItem = new OrderItem();
            orderItem.setVariant(variant);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(variant.getPrice());
            orderItem.setCostPrice(variant.getProduct().getCostPrice());
            orderItem.setSubtotal(lineSubtotal);
            order.addItem(orderItem);

            StockAdjustment adjustment = new StockAdjustment();
            adjustment.setVariant(variant);
            adjustment.setCreatedBy(user);
            adjustment.setType(StockAdjustmentType.SALE);
            adjustment.setQuantity(-cartItem.getQuantity());
            adjustment.setReason("Checkout " + order.getOrderNumber());
            adjustmentRepository.save(adjustment);
        }
        order.setSubtotal(subtotal);
        BigDecimal discount = promotionService.discountFor(request.getPromotionCode(), subtotal);
        order.setDiscount(discount);
        order.setPromotionCode(request.getPromotionCode() == null || request.getPromotionCode().isBlank()
                ? null : request.getPromotionCode().trim().toUpperCase(Locale.ROOT));
        order.setTotalAmount(subtotal.subtract(discount).add(order.getDeliveryFee()));

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("USD");
        payment.setStatus(PaymentStatus.PENDING);
        if (request.getPaymentMethod() == PaymentMethod.BANK_QR) {
            payment.setQrCode(qrCodeUrl.trim());
        }
        order.setPayment(payment);
        addHistory(order, OrderStatus.PENDING, "Order placed");

        Order saved = orderRepository.saveAndFlush(order);
        warrantyService.createForOrder(saved.getId());
        notificationService.notifyUser(user.getId(), "Order placed",
                "Your order " + saved.getOrderNumber() + " has been placed.");
        auditLogService.record(email, "ORDER_CREATED", "Order", saved.getId(), saved.getOrderNumber());
        cart.getItems().clear();
        cartRepository.save(cart);
        return toResponse(saved);
    }

    @Override
    public Page<OrderResponse> getMine(String email, Pageable pageable) {
        return toResponses(orderRepository.findByUserEmailIgnoreCase(email, pageable));
    }

    @Override
    public OrderResponse getMineById(String email, Long orderId) {
        Order order = orderRepository.findByIdAndUserEmailIgnoreCase(orderId, email)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return toResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse cancelMine(String email, Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        if (!order.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new ResourceNotFoundException("Order", "id", orderId);
        }
        User actor = order.getUser();
        cancelOrder(order, actor, "Cancelled by customer");
        Order saved = orderRepository.saveAndFlush(order);
        auditLogService.record(email, "ORDER_CANCELLED", "Order", saved.getId(), saved.getOrderNumber());
        notificationService.notifyUser(actor.getId(), "Order cancelled",
                "Your order " + saved.getOrderNumber() + " was cancelled.");
        return toResponse(saved);
    }

    @Override
    public Page<OrderResponse> getAll(Pageable pageable) {
        return toResponses(orderRepository.findAll(pageable));
    }

    @Override
    @Transactional
    public OrderResponse updateStatus(Long orderId, String actorEmail, OrderStatusUpdateRequest request) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", actorEmail));
        OrderStatus targetStatus = request.getStatus();
        if (targetStatus == OrderStatus.CANCELLED) {
            cancelOrder(order, actor, normalizedNote(request.getNote(), "Cancelled by administrator"));
        } else {
            if (targetStatus == OrderStatus.CONFIRMED
                    && order.getPayment() != null
                    && order.getPayment().getPaymentMethod() == PaymentMethod.BANK_QR
                    && order.getPayment().getStatus() != PaymentStatus.PAID) {
                throw new BadRequestException("Confirm the bank payment before confirming this order");
            }
            validateTransition(order.getOrderStatus(), targetStatus);
            order.setOrderStatus(targetStatus);
            addHistory(order, targetStatus, request.getNote());
        }
        if (targetStatus == OrderStatus.DELIVERED) warrantyService.activateForOrder(orderId);
        Order saved = orderRepository.saveAndFlush(order);
        auditLogService.record(actorEmail, "ORDER_STATUS_UPDATED", "Order", orderId, targetStatus.name());
        notificationService.notifyUser(order.getUser().getId(), "Order status updated",
                "Your order " + order.getOrderNumber() + " is now " + targetStatus.name() + ".");
        return toResponse(saved);
    }

    private void cancelOrder(Order order, User actor, String note) {
        OrderStatus current = order.getOrderStatus();
        if (current != OrderStatus.PENDING && current != OrderStatus.CONFIRMED
                && current != OrderStatus.PROCESSING) {
            throw new BadRequestException("This order can no longer be cancelled");
        }
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("Paid orders require a refund before cancellation");
        }
        for (OrderItem item : order.getItems().stream()
                .sorted(Comparator.comparing(orderItem -> orderItem.getVariant().getId())).toList()) {
            Inventory inventory = inventoryRepository.findByVariantIdForUpdate(item.getVariant().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Inventory", "variantId", item.getVariant().getId()));
            try {
                inventory.setQuantity(Math.addExact(inventory.getQuantity(), item.getQuantity()));
            } catch (ArithmeticException ex) {
                throw new BadRequestException("Stock quantity is out of range for " + item.getVariant().getSku());
            }
            StockAdjustment adjustment = new StockAdjustment();
            adjustment.setVariant(item.getVariant());
            adjustment.setCreatedBy(actor);
            adjustment.setType(StockAdjustmentType.CANCELLATION);
            adjustment.setQuantity(item.getQuantity());
            adjustment.setReason("Cancellation " + order.getOrderNumber());
            adjustmentRepository.save(adjustment);
        }
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PENDING) {
            order.getPayment().setStatus(PaymentStatus.FAILED);
        }
        order.setOrderStatus(OrderStatus.CANCELLED);
        addHistory(order, OrderStatus.CANCELLED, note);
    }

    private void validateTransition(OrderStatus current, OrderStatus next) {
        boolean valid = switch (current) {
            case PENDING -> next == OrderStatus.CONFIRMED;
            case CONFIRMED -> next == OrderStatus.PROCESSING;
            case PROCESSING -> next == OrderStatus.SHIPPED;
            case SHIPPED -> next == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
        if (!valid) {
            throw new BadRequestException("Invalid order status transition from " + current + " to " + next);
        }
    }

    private void addHistory(Order order, OrderStatus status, String note) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.setStatus(status.name());
        history.setNote(note);
        order.addStatusHistory(history);
    }

    private String normalizedNote(String note, String defaultNote) {
        return note == null || note.isBlank() ? defaultNote : note.trim();
    }

    private OrderResponse toResponse(Order order) {
        return OrderResponse.from(order, historyRepository.findByOrderIdOrderByCreatedAtAsc(order.getId()));
    }

    private Page<OrderResponse> toResponses(Page<Order> orders) {
        if (orders.isEmpty()) {
            return orders.map(order -> OrderResponse.from(order, List.of()));
        }
        Map<Long, List<OrderStatusHistory>> histories = historyRepository
                .findByOrderIdInOrderByCreatedAtAsc(orders.getContent().stream().map(Order::getId).toList())
                .stream().collect(Collectors.groupingBy(history -> history.getOrder().getId()));
        return orders.map(order -> OrderResponse.from(order,
                histories.getOrDefault(order.getId(), List.of())));
    }
}
