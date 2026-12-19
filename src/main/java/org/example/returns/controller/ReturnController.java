package org.example.returns.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.returns.dto.ReturnCreateRequest;
import org.example.returns.dto.ReturnDecisionRequest;
import org.example.returns.dto.ReturnResponse;
import org.example.returns.service.ReturnService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/returns")
@RequiredArgsConstructor
@Validated
public class ReturnController {
    private final ReturnService service;

    @PostMapping
    public ResponseEntity<ApiResponse<ReturnResponse>> create(Authentication auth,
            @Valid @RequestBody ReturnCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("Return request submitted",
                service.create(auth.getName(), request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Page<ReturnResponse>>> getMine(Authentication auth,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Return requests retrieved", service.getMine(auth.getName(), pageRequest(page, size))));
    }

    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<Page<ReturnResponse>>> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Return requests retrieved", service.getAll(pageRequest(page, size))));
    }

    @PatchMapping("/{id}/decision") @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<ReturnResponse>> decide(Authentication auth, @PathVariable @Positive Long id,
            @RequestParam boolean approve, @Valid @RequestBody ReturnDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Return request reviewed",
                service.decide(auth.getName(), id, approve, request)));
    }

    @PatchMapping("/{id}/refund-paid") @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<ReturnResponse>> refundPaid(Authentication auth,
            @PathVariable @Positive Long id, @Valid @RequestBody ReturnDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Refund marked as paid",
                service.markRefundPaid(auth.getName(), id, request)));
    }

    private PageRequest pageRequest(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
