package org.example.inventory.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.inventory.dto.request.StockAdjustmentRequest;
import org.example.inventory.dto.request.InventoryThresholdRequest;
import org.example.inventory.dto.response.InventoryResponse;
import org.example.inventory.dto.response.StockAdjustmentResponse;
import org.example.inventory.entity.Inventory;
import org.example.inventory.entity.StockAdjustment;
import org.example.inventory.entity.StockAdjustmentType;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.product.repository.ProductVariantRepository;
import org.example.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockAdjustmentRepository adjustmentRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;

    @Override
    public List<InventoryResponse> getAll() {
        return inventoryRepository.findAllWithVariant().stream().map(InventoryResponse::from).toList();
    }

    @Override
    public List<InventoryResponse> getLowStock() {
        return inventoryRepository.findLowStock().stream().map(InventoryResponse::from).toList();
    }

    @Override
    public InventoryResponse getByVariantId(Long variantId) {
        Inventory inventory = inventoryRepository.findWithVariantByVariantId(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "variantId", variantId));
        return InventoryResponse.from(inventory);
    }

    @Override
    @Transactional
    public InventoryResponse updateThreshold(Long variantId, InventoryThresholdRequest request) {
        Inventory inventory = inventoryRepository.findByVariantIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "variantId", variantId));
        inventory.setLowStockThreshold(request.getLowStockThreshold());
        return InventoryResponse.from(inventoryRepository.save(inventory));
    }

    @Override
    @Transactional
    public InventoryResponse adjust(String email, StockAdjustmentRequest request) {
        var variant = variantRepository.findById(request.getVariantId())
                .orElseThrow(() -> new ResourceNotFoundException("ProductVariant", "id", request.getVariantId()));
        var user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        Inventory inventory = inventoryRepository.findByVariantIdForUpdate(variant.getId())
                .orElseGet(() -> {
                    Inventory created = new Inventory();
                    created.setVariant(variant);
                    return created;
                });

        int before = inventory.getQuantity();
        int after;
        try {
            if (request.getType() != StockAdjustmentType.SET && request.getQuantity() < 1) {
                throw new BadRequestException("Increase and decrease quantities must be greater than zero");
            }
            after = switch (request.getType()) {
                case INCREASE -> Math.addExact(before, request.getQuantity());
                case DECREASE -> Math.subtractExact(before, request.getQuantity());
                case SET -> request.getQuantity();
                case SALE, CANCELLATION, PURCHASE -> throw new BadRequestException(
                        "This stock adjustment type is reserved for order processing");
            };
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Stock quantity is out of range");
        }
        if (after < 0) {
            throw new BadRequestException("Stock quantity cannot be negative");
        }

        inventory.setQuantity(after);
        Inventory saved = inventoryRepository.save(inventory);

        StockAdjustment adjustment = new StockAdjustment();
        adjustment.setVariant(variant);
        adjustment.setCreatedBy(user);
        adjustment.setType(request.getType());
        adjustment.setQuantity(after - before);
        adjustment.setReason(request.getReason());
        adjustmentRepository.save(adjustment);
        return InventoryResponse.from(saved);
    }

    @Override
    public List<StockAdjustmentResponse> getAdjustments() {
        return adjustmentRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(StockAdjustmentResponse::from).toList();
    }
}
