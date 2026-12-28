package org.example.warranty.service;

import lombok.RequiredArgsConstructor;
import org.example.audit.service.AuditLogService;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.notification.service.NotificationService;
import org.example.order.entity.Order;
import org.example.order.entity.OrderItem;
import org.example.order.repository.OrderRepository;
import org.example.user.entity.User;
import org.example.warranty.dto.WarrantyClaimRequest;
import org.example.warranty.dto.WarrantyResponse;
import org.example.warranty.entity.Warranty;
import org.example.warranty.entity.WarrantyStatus;
import org.example.warranty.repository.WarrantyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WarrantyServiceImpl implements WarrantyService {
    private final WarrantyRepository repository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Override @Transactional
    public void createForOrder(Long orderId) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        for (OrderItem item : order.getItems()) {
            int months = item.getVariant().getProduct().getWarrantyMonths();
            for (int unit = 1; unit <= item.getQuantity(); unit++) {
                Warranty warranty = new Warranty();
                warranty.setOrder(order);
                warranty.setOrderItem(item);
                warranty.setUser(order.getUser());
                warranty.setUnitNumber(unit);
                warranty.setWarrantyMonths(months);
                warranty.setStatus(months > 0 ? WarrantyStatus.PENDING : WarrantyStatus.VOID);
                repository.save(warranty);
            }
        }
    }

    @Override @Transactional
    public void activateForOrder(Long orderId) {
        for (Warranty warranty : repository.findByOrderId(orderId)) {
            if (warranty.getStatus() == WarrantyStatus.PENDING) {
                LocalDate start = LocalDate.now();
                warranty.setStartsAt(start);
                warranty.setExpiresAt(start.plusMonths(warranty.getWarrantyMonths()));
                warranty.setStatus(WarrantyStatus.ACTIVE);
            }
        }
    }

    @Override @Transactional
    public void voidForOrder(Long orderId) {
        for (Warranty warranty : repository.findByOrderId(orderId)) {
            if (warranty.getStatus() == WarrantyStatus.PENDING) {
                warranty.setStatus(WarrantyStatus.VOID);
            }
        }
    }

    @Override public Page<WarrantyResponse> getMine(User user, Pageable pageable) {
        return repository.findByUserId(user.getId(), pageable).map(WarrantyResponse::from);
    }

    @Override public WarrantyResponse lookupMineBySerial(User user, String serial) {
        Warranty warranty = repository.findBySerialNumberIgnoreCaseAndUserId(serial.trim(), user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Warranty", "serialNumber", serial));
        return WarrantyResponse.from(warranty);
    }

    @Override public Page<WarrantyResponse> getAll(Pageable pageable) {
        return repository.findAll(pageable).map(WarrantyResponse::from);
    }

    @Override @Transactional
    public WarrantyResponse assignSerial(User actor, Long id, String serial) {
        Warranty warranty = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warranty", "id", id));
        String normalized = serial.trim().toUpperCase(java.util.Locale.ROOT);
        repository.findBySerialNumberIgnoreCase(normalized).filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new DuplicateResourceException("Warranty", "serialNumber", normalized); });
        if (warranty.getSerialNumber() != null && !warranty.getSerialNumber().equalsIgnoreCase(normalized))
            throw new BadRequestException("A serial number cannot be changed after assignment");
        warranty.setSerialNumber(normalized);
        Warranty saved = repository.saveAndFlush(warranty);
        auditLogService.record(actor.getEmail(), "WARRANTY_SERIAL_ASSIGNED", "Warranty", id, normalized);
        return WarrantyResponse.from(saved);
    }

    @Override @Transactional
    public WarrantyResponse claim(User user, Long id, WarrantyClaimRequest request) {
        Warranty warranty = repository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Warranty", "id", id));
        if (warranty.getStatus() != WarrantyStatus.ACTIVE || warranty.getExpiresAt() == null
                || warranty.getExpiresAt().isBefore(LocalDate.now()))
            throw new BadRequestException("This warranty is not currently eligible for a claim");
        if (warranty.getSerialNumber() == null)
            throw new BadRequestException("The product serial number must be recorded before a warranty claim");
        warranty.setStatus(WarrantyStatus.CLAIM_REQUESTED);
        warranty.setClaimNote(request.getNote().trim());
        Warranty saved = repository.saveAndFlush(warranty);
        notificationService.notifyUser(warranty.getUser().getId(), "Warranty claim received",
                "Your warranty claim for serial " + warranty.getSerialNumber() + " is under review.");
        auditLogService.record(user.getEmail(), "WARRANTY_CLAIM_REQUESTED", "Warranty", id, request.getNote().trim());
        return WarrantyResponse.from(saved);
    }

    @Override @Transactional
    public WarrantyResponse decideClaim(User actor, Long id, boolean approve, WarrantyClaimRequest request) {
        Warranty warranty = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warranty", "id", id));
        if (warranty.getStatus() != WarrantyStatus.CLAIM_REQUESTED)
            throw new BadRequestException("Only requested warranty claims can be reviewed");
        warranty.setStatus(approve ? WarrantyStatus.CLAIM_APPROVED : WarrantyStatus.CLAIM_REJECTED);
        if (request.getNote() != null && !request.getNote().isBlank()) {
            String staffNote = "Staff: " + request.getNote().trim();
            String existingNote = warranty.getClaimNote();
            String combined = (existingNote == null || existingNote.isBlank())
                    ? staffNote
                    : existingNote + "\n" + staffNote;
            warranty.setClaimNote(combined.length() > 500 ? combined.substring(0, 500) : combined);
        }
        Warranty saved = repository.saveAndFlush(warranty);
        String decision = approve ? "approved" : "rejected";
        notificationService.notifyUser(warranty.getUser().getId(), "Warranty claim " + decision,
                "Your warranty claim for serial " + warranty.getSerialNumber() + " was " + decision + ".");
        auditLogService.record(actor.getEmail(), "WARRANTY_CLAIM_" + (approve ? "APPROVED" : "REJECTED"),
                "Warranty", id, request.getNote());
        return WarrantyResponse.from(saved);
    }
}
