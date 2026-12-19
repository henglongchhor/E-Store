package org.example.promotion.service;

import org.example.common.exception.BadRequestException;
import org.example.promotion.dto.PromotionRequest;
import org.example.promotion.entity.DiscountType;
import org.example.promotion.entity.Promotion;
import org.example.promotion.repository.PromotionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PromotionServiceImplTest {
    private final PromotionRepository repository = mock(PromotionRepository.class);
    private final PromotionServiceImpl service = new PromotionServiceImpl(repository);

    @Test
    void appliesCappedPercentageAndConsumesUsageOnlyAtCheckout() {
        Promotion promotion = new Promotion();
        promotion.setCode("SAVE10");
        promotion.setActive(true);
        promotion.setDiscountType(DiscountType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("10"));
        promotion.setMinimumSpend(BigDecimal.ZERO);
        promotion.setMaximumDiscount(new BigDecimal("5.00"));
        promotion.setUsageCount(0);
        when(repository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(promotion));
        when(repository.findByCodeForUpdate("SAVE10")).thenReturn(Optional.of(promotion));

        assertEquals(new BigDecimal("5.00"), service.calculateDiscount("save10", new BigDecimal("100.00")));
        assertEquals(0, promotion.getUsageCount());
        assertEquals(new BigDecimal("5.00"), service.discountFor("SAVE10", new BigDecimal("100.00")));
        assertEquals(1, promotion.getUsageCount());
    }

    @Test
    void rejectsInactivePromotion() {
        Promotion promotion = new Promotion();
        promotion.setCode("OLD");
        promotion.setActive(false);
        when(repository.findByCodeIgnoreCase("OLD")).thenReturn(Optional.of(promotion));
        assertThrows(BadRequestException.class,
                () -> service.calculateDiscount("OLD", new BigDecimal("25.00")));
    }
}
