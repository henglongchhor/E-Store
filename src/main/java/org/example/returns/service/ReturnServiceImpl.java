package org.example.returns.service;

import lombok.RequiredArgsConstructor;
import org.example.audit.service.AuditLogService;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.notification.service.NotificationService;
import org.example.order.entity.Order;
import org.example.order.entity.OrderItem;
import org.example.order.entity.OrderStatus;
import org.example.order.repository.OrderRepository;
import org.example.returns.dto.ReturnCreateRequest;
import org.example.returns.dto.ReturnDecisionRequest;
import org.example.returns.dto.ReturnItemRequest;
import org.example.returns.dto.ReturnResponse;
import org.example.returns.entity.Return;
import org.example.returns.entity.ReturnItem;
import org.example.returns.entity.ReturnStatus;
import org.example.returns.repository.ReturnItemRepository;
import org.example.returns.repository.ReturnRepository;
import org.example.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReturnServiceImpl implements ReturnService {
    private final ReturnRepository repository;
    private final ReturnItemRepository itemRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Override @Transactional
    public ReturnResponse create(String email, ReturnCreateRequest request) {
        Order order = orderRepository.findByIdAndUserEmailIgnoreCaseForUpdate(request.getOrderId(), email)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", request.getOrderId()));
        if (order.getOrderStatus() != OrderStatus.DELIVERED)
            throw new BadRequestException("Returns may only be requested for delivered orders");
        User user = order.getUser();
        Return ret = new Return();
        ret.setOrder(order);
        ret.setUser(user);
        ret.setRequestReason(request.getReason().trim());
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal priorRefunds = itemRepository.findByOrderId(order.getId()).stream()
                .filter(i -> i.getReturnRequest().getStatus() != ReturnStatus.REJECTED)
                .map(ReturnItem::getRefundAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainingOrderValue = order.getTotalAmount().subtract(priorRefunds);
        Set<Long> uniqueIds = new HashSet<>();
        for (ReturnItemRequest requested : request.getItems()) {
            if (!uniqueIds.add(requested.getOrderItemId()))
                throw new BadRequestException("Each order item may only appear once");
            OrderItem orderItem = order.getItems().stream()
                    .filter(i -> i.getId().equals(requested.getOrderItemId())).findFirst()
                    .orElseThrow(() -> new BadRequestException("Return item does not belong to this order"));
            int prior = itemRepository.findByOrderItemId(orderItem.getId()).stream()
                    .filter(i -> i.getReturnRequest().getStatus() != ReturnStatus.REJECTED)
                    .mapToInt(ReturnItem::getQuantity).sum();
            if (requested.getQuantity() > orderItem.getQuantity() - prior)
                throw new BadRequestException("Return quantity exceeds the remaining quantity for order item "
                        + orderItem.getId());
            BigDecimal grossAmount = orderItem.getUnitPrice().multiply(BigDecimal.valueOf(requested.getQuantity()));
            BigDecimal discountShare = order.getSubtotal().signum() == 0 ? BigDecimal.ZERO
                    : grossAmount.multiply(order.getDiscount())
                            .divide(order.getSubtotal(), 2, RoundingMode.HALF_UP);
            BigDecimal amount = grossAmount.subtract(discountShare).max(BigDecimal.ZERO);
            BigDecimal remainingAfterPriorLines = remainingOrderValue.subtract(total);
            amount = amount.min(remainingAfterPriorLines);
            if (amount.signum() <= 0)
                throw new BadRequestException("No refundable order value remains");
            ReturnItem item = new ReturnItem();
            item.setOrderItem(orderItem);
            item.setQuantity(requested.getQuantity());
            item.setRefundAmount(amount);
            ret.addItem(item);
            total = total.add(amount);
        }
        ret.setRefundAmount(total);
        Return saved = repository.saveAndFlush(ret);
        notificationService.notifyUser(user.getId(), "Return request received",
                "Your return request for order " + order.getOrderNumber() + " is pending staff review.");
        auditLogService.record(email, "RETURN_REQUESTED", "Return", saved.getId(), order.getOrderNumber());
        return ReturnResponse.from(saved);
    }

    @Override public Page<ReturnResponse> getMine(String email, Pageable pageable) {
        return repository.findByUserEmailIgnoreCase(email, pageable).map(ReturnResponse::from);
    }

    @Override public Page<ReturnResponse> getAll(Pageable pageable) {
        return repository.findAll(pageable).map(ReturnResponse::from);
    }

    @Override @Transactional
    public ReturnResponse decide(String actor, Long id, boolean approve, ReturnDecisionRequest request) {
        Return ret = repository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Return", "id", id));
        if (ret.getStatus() != ReturnStatus.PENDING)
            throw new BadRequestException("Only pending return requests can be reviewed");
        ret.setStatus(approve ? ReturnStatus.APPROVED : ReturnStatus.REJECTED);
        ret.setStaffNote(normalizedNote(request.getNote()));
        Return saved = repository.saveAndFlush(ret);
        String decision = approve ? "approved" : "rejected";
        notificationService.notifyUser(ret.getUser().getId(), "Return request " + decision,
                "Your return request for order " + ret.getOrder().getOrderNumber() + " was " + decision + ".");
        auditLogService.record(actor, "RETURN_" + (approve ? "APPROVED" : "REJECTED"),
                "Return", id, ret.getStaffNote());
        return ReturnResponse.from(saved);
    }

    @Override @Transactional
    public ReturnResponse markRefundPaid(String actor, Long id, ReturnDecisionRequest request) {
        Return ret = repository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Return", "id", id));
        if (ret.getStatus() != ReturnStatus.APPROVED)
            throw new BadRequestException("Only approved returns can be marked refunded");
        ret.setStatus(ReturnStatus.REFUNDED);
        ret.setRefundPaidAt(java.time.LocalDateTime.now());
        if (request.getNote() != null && !request.getNote().isBlank()) ret.setStaffNote(request.getNote().trim());
        Return saved = repository.saveAndFlush(ret);
        notificationService.notifyUser(ret.getUser().getId(), "Refund marked as paid",
                "The refund for return request " + id + " has been manually marked paid.");
        auditLogService.record(actor, "REFUND_MARKED_PAID", "Return", id, ret.getStaffNote());
        return ReturnResponse.from(saved);
    }

    private String normalizedNote(String note) {
        return note == null || note.isBlank() ? null : note.trim();
    }
}
