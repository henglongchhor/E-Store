package org.example.promotion.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.promotion.dto.PromotionRequest;
import org.example.promotion.dto.PromotionResponse;
import org.example.promotion.entity.DiscountType;
import org.example.promotion.entity.Promotion;
import org.example.promotion.repository.PromotionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromotionServiceImpl implements PromotionService {
    private final PromotionRepository repository;

    @Override public List<PromotionResponse> getAll() {
        return repository.findAll().stream().map(PromotionResponse::from).toList();
    }

    @Override public List<PromotionResponse> getActive() {
        LocalDateTime now = LocalDateTime.now();
        return repository.findByActiveTrueOrderByEndsAtAsc().stream()
                .filter(p -> (p.getStartsAt() == null || !now.isBefore(p.getStartsAt()))
                        && (p.getEndsAt() == null || !now.isAfter(p.getEndsAt()))
                        && (p.getUsageLimit() == null || p.getUsageCount() < p.getUsageLimit()))
                .map(PromotionResponse::from).toList();
    }

    @Override public PromotionResponse getById(Long id) {
        return PromotionResponse.from(repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Promotion", "id", id)));
    }

    @Override @Transactional
    public PromotionResponse create(PromotionRequest request) {
        String code = normalizeCode(request.getCode());
        if (repository.existsByCodeIgnoreCase(code)) throw new DuplicateResourceException("Promotion", "code", code);
        Promotion p = new Promotion();
        apply(p, request, code);
        return PromotionResponse.from(repository.save(p));
    }

    @Override @Transactional
    public PromotionResponse update(Long id, PromotionRequest request) {
        Promotion p = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Promotion", "id", id));
        String code = normalizeCode(request.getCode());
        if (!p.getCode().equalsIgnoreCase(code) && repository.existsByCodeIgnoreCase(code))
            throw new DuplicateResourceException("Promotion", "code", code);
        apply(p, request, code);
        return PromotionResponse.from(repository.save(p));
    }

    @Override @Transactional
    public PromotionResponse setActive(Long id, boolean active) {
        Promotion p = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Promotion", "id", id));
        p.setActive(active);
        return PromotionResponse.from(repository.save(p));
    }

    @Override @Transactional
    public void delete(Long id) {
        Promotion p = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Promotion", "id", id));
        if (p.getUsageCount() > 0)
            throw new BadRequestException("A used promotion cannot be deleted; deactivate it instead");
        repository.delete(p);
    }

    @Override @Transactional
    public BigDecimal discountFor(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) return BigDecimal.ZERO;
        Promotion p = repository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new BadRequestException("Promotion code is invalid"));
        BigDecimal discount = calculate(p, subtotal);
        p.setUsageCount(p.getUsageCount() + 1);
        return discount;
    }

    @Override
    public BigDecimal calculateDiscount(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) return BigDecimal.ZERO;
        Promotion p = repository.findByCodeIgnoreCase(normalizeCode(code))
                .orElseThrow(() -> new BadRequestException("Promotion code is invalid"));
        return calculate(p, subtotal);
    }

    private BigDecimal calculate(Promotion p, BigDecimal subtotal) {
        LocalDateTime now = LocalDateTime.now();
        if (!p.isActive() || (p.getStartsAt() != null && now.isBefore(p.getStartsAt()))
                || (p.getEndsAt() != null && now.isAfter(p.getEndsAt()))
                || (p.getUsageLimit() != null && p.getUsageCount() >= p.getUsageLimit()))
            throw new BadRequestException("Promotion is not currently available");
        if (subtotal.compareTo(p.getMinimumSpend()) < 0)
            throw new BadRequestException("Order subtotal does not meet the promotion minimum spend");
        BigDecimal value = p.getDiscountType() == DiscountType.PERCENTAGE
                ? subtotal.multiply(p.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : p.getDiscountValue();
        if (p.getMaximumDiscount() != null) value = value.min(p.getMaximumDiscount());
        value = value.min(subtotal).setScale(2, RoundingMode.HALF_UP);
        return value;
    }

    private void apply(Promotion p, PromotionRequest r, String code) {
        if (r.getDiscountType() == DiscountType.PERCENTAGE && r.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0)
            throw new BadRequestException("Percentage discount cannot exceed 100");
        if (r.getStartsAt() != null && r.getEndsAt() != null && r.getEndsAt().isBefore(r.getStartsAt()))
            throw new BadRequestException("Promotion end must not be before its start");
        p.setCode(code);
        p.setName(r.getName().trim());
        p.setDescription(r.getDescription() == null ? null : r.getDescription().trim());
        p.setDiscountType(r.getDiscountType());
        p.setDiscountValue(r.getDiscountValue());
        p.setMinimumSpend(r.getMinimumSpend() == null ? BigDecimal.ZERO : r.getMinimumSpend());
        p.setMaximumDiscount(r.getMaximumDiscount());
        p.setUsageLimit(r.getUsageLimit());
        p.setActive(r.isActive());
        p.setStartsAt(r.getStartsAt());
        p.setEndsAt(r.getEndsAt());
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
