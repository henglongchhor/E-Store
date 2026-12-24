package org.example.warranty.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.warranty.dto.WarrantyClaimRequest;
import org.example.warranty.dto.WarrantyResponse;
import org.example.warranty.dto.WarrantySerialRequest;
import org.example.warranty.service.WarrantyService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/warranties")
@RequiredArgsConstructor
@Validated
public class WarrantyController {
    private final WarrantyService service;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Page<WarrantyResponse>>> getMine(Authentication auth,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Warranties retrieved", service.getMine(currentUserResolver.resolve(auth),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")))));
    }

    @GetMapping("/me/serial/{serial}")
    public ResponseEntity<ApiResponse<WarrantyResponse>> lookup(Authentication auth,
            @PathVariable @NotBlank String serial) {
        return ResponseEntity.ok(ApiResponse.ok("Warranty retrieved",
                service.lookupMineBySerial(currentUserResolver.resolve(auth), serial)));
    }

    @PostMapping("/me/{id}/claim")
    public ResponseEntity<ApiResponse<WarrantyResponse>> claim(Authentication auth,
            @PathVariable @Positive Long id, @Valid @RequestBody WarrantyClaimRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Warranty claim submitted",
                service.claim(currentUserResolver.resolve(auth), id, request)));
    }

    @GetMapping("/admin") @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<Page<WarrantyResponse>>> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Warranties retrieved", service.getAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")))));
    }

    @PatchMapping("/admin/{id}/serial") @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<WarrantyResponse>> assignSerial(Authentication auth,
            @PathVariable @Positive Long id, @Valid @RequestBody WarrantySerialRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Serial number assigned",
                service.assignSerial(currentUserResolver.resolve(auth), id, request.getSerialNumber())));
    }

    @PatchMapping("/admin/{id}/claim-decision") @PreAuthorize("hasAnyRole('ADMIN','STAFF','CASHIER')")
    public ResponseEntity<ApiResponse<WarrantyResponse>> decide(Authentication auth,
            @PathVariable @Positive Long id, @RequestParam boolean approve,
            @Valid @RequestBody WarrantyClaimRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Warranty claim reviewed",
                service.decideClaim(currentUserResolver.resolve(auth), id, approve, request)));
    }
}
