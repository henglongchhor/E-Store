package org.example.purchase.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.purchase.dto.request.PurchaseCreateRequest;
import org.example.purchase.dto.response.PurchaseResponse;
import org.example.purchase.service.PurchaseService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/purchases")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class PurchaseController {

    private final PurchaseService purchaseService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping("/receive")
    public ResponseEntity<ApiResponse<PurchaseResponse>> receive(
            Authentication authentication,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PurchaseCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Purchase received and stock updated successfully",
                purchaseService.receive(currentUserResolver.resolve(authentication), request, idempotencyKey)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PurchaseResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok("Purchases retrieved successfully", purchaseService.getAll()));
    }
}
