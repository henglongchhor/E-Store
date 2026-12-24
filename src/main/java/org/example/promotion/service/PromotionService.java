package org.example.promotion.service;

import org.example.promotion.dto.PromotionRequest;
import org.example.promotion.dto.PromotionResponse;

import java.math.BigDecimal;
import java.util.List;

public interface PromotionService {
    List<PromotionResponse> getAll();
    List<PromotionResponse> getActive();
    PromotionResponse getById(Long id);
    PromotionResponse create(PromotionRequest request);
    PromotionResponse update(Long id, PromotionRequest request);
    PromotionResponse setActive(Long id, boolean active);
    void delete(Long id);
    BigDecimal discountFor(String code, BigDecimal subtotal);
    BigDecimal calculateDiscount(String code, BigDecimal subtotal);
}
