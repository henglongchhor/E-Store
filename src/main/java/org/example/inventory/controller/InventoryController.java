package org.example.inventory.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.inventory.dto.request.StockAdjustmentRequest;
import org.example.inventory.dto.request.InventoryThresholdRequest;
import org.example.inventory.dto.response.InventoryResponse;
import org.example.inventory.dto.response.StockAdjustmentResponse;
import org.example.inventory.service.InventoryService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class InventoryController {

    private final InventoryService inventoryService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping
    public ResponseEntity<ApiResponse<List<InventoryResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok("Inventory retrieved successfully", inventoryService.getAll()));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse<List<InventoryResponse>>> getLowStock() {
        return ResponseEntity.ok(ApiResponse.ok("Low stock retrieved successfully", inventoryService.getLowStock()));
    }

    @GetMapping("/variants/{variantId}")
    public ResponseEntity<ApiResponse<InventoryResponse>> getByVariant(
            @PathVariable @Positive Long variantId) {
        return ResponseEntity.ok(ApiResponse.ok("Inventory retrieved successfully",
                inventoryService.getByVariantId(variantId)));
    }

    @PatchMapping("/variants/{variantId}/threshold")
    public ResponseEntity<ApiResponse<InventoryResponse>> updateThreshold(
            @PathVariable @Positive Long variantId,
            @Valid @RequestBody InventoryThresholdRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Low stock threshold updated successfully",
                inventoryService.updateThreshold(variantId, request)));
    }

    @PostMapping("/adjustments")
    public ResponseEntity<ApiResponse<InventoryResponse>> adjust(
            Authentication authentication, @Valid @RequestBody StockAdjustmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Stock adjusted successfully", inventoryService.adjust(currentUserResolver.resolve(authentication), request)));
    }

    @GetMapping("/adjustments")
    public ResponseEntity<ApiResponse<List<StockAdjustmentResponse>>> getAdjustments() {
        return ResponseEntity.ok(ApiResponse.ok("Stock adjustments retrieved successfully",
                inventoryService.getAdjustments()));
    }
}
