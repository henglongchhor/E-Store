package org.example.inventory.service;

import org.example.inventory.dto.request.StockAdjustmentRequest;
import org.example.inventory.dto.request.InventoryThresholdRequest;
import org.example.inventory.dto.response.InventoryResponse;
import org.example.inventory.dto.response.StockAdjustmentResponse;
import org.example.user.entity.User;

import java.util.List;

public interface InventoryService {
    List<InventoryResponse> getAll();

    List<InventoryResponse> getLowStock();

    InventoryResponse getByVariantId(Long variantId);

    InventoryResponse updateThreshold(Long variantId, InventoryThresholdRequest request);

    InventoryResponse adjust(User actor, StockAdjustmentRequest request);

    List<StockAdjustmentResponse> getAdjustments();
}
