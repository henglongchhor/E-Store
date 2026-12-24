package org.example.promotion.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.audit.service.AuditLogService;
import org.example.promotion.dto.PromotionRequest;
import org.example.promotion.dto.PromotionResponse;
import org.example.promotion.service.PromotionService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/promotions")
@RequiredArgsConstructor
@Validated
public class PromotionController {
    private final PromotionService service;
    private final AuditLogService auditLogService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<BigDecimal>> validate(@RequestParam String code,
            @RequestParam @DecimalMin(value = "0.01") BigDecimal subtotal) {
        return ResponseEntity.ok(ApiResponse.ok("Promotion discount calculated",
                service.calculateDiscount(code, subtotal)));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<PromotionResponse>>> active() {
        return ResponseEntity.ok(ApiResponse.ok("Active promotions retrieved", service.getActive()));
    }

    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<List<PromotionResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok("Promotions retrieved", service.getAll()));
    }

    @GetMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<PromotionResponse>> get(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Promotion retrieved", service.getById(id)));
    }

    @PostMapping @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PromotionResponse>> create(Authentication auth,
            @Valid @RequestBody PromotionRequest request) {
        String actorEmail = currentUserResolver.resolve(auth).getEmail();
        PromotionResponse result = service.create(request);
        auditLogService.record(actorEmail, "PROMOTION_CREATED", "Promotion", result.getId(), result.getCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Promotion created", result));
    }

    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PromotionResponse>> update(Authentication auth, @PathVariable @Positive Long id,
            @Valid @RequestBody PromotionRequest request) {
        String actorEmail = currentUserResolver.resolve(auth).getEmail();
        PromotionResponse result = service.update(id, request);
        auditLogService.record(actorEmail, "PROMOTION_UPDATED", "Promotion", id, result.getCode());
        return ResponseEntity.ok(ApiResponse.ok("Promotion updated", result));
    }

    @PatchMapping("/{id}/active") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PromotionResponse>> activate(Authentication auth, @PathVariable @Positive Long id,
            @RequestParam boolean active) {
        String actorEmail = currentUserResolver.resolve(auth).getEmail();
        PromotionResponse result = service.setActive(id, active);
        auditLogService.record(actorEmail, active ? "PROMOTION_ACTIVATED" : "PROMOTION_DEACTIVATED",
                "Promotion", id, result.getCode());
        return ResponseEntity.ok(ApiResponse.ok("Promotion activation updated", result));
    }

    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(Authentication auth, @PathVariable @Positive Long id) {
        String actorEmail = currentUserResolver.resolve(auth).getEmail();
        service.delete(id);
        auditLogService.record(actorEmail, "PROMOTION_DELETED", "Promotion", id, null);
        return ResponseEntity.ok(ApiResponse.ok("Promotion deleted", null));
    }
}
