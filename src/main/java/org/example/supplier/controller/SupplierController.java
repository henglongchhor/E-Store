package org.example.supplier.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.supplier.dto.request.SupplierCreateRequest;
import org.example.supplier.dto.request.SupplierUpdateRequest;
import org.example.supplier.dto.response.SupplierResponse;
import org.example.supplier.entity.SupplierStatus;
import org.example.supplier.service.SupplierService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class SupplierController {

    private final SupplierService supplierService;

    @PostMapping
    public ResponseEntity<ApiResponse<SupplierResponse>> create(
            @Valid @RequestBody SupplierCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Supplier created successfully", supplierService.create(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SupplierResponse>>> getAll(
            @RequestParam(required = false) SupplierStatus status) {
        return ResponseEntity.ok(ApiResponse.ok("Suppliers retrieved successfully", supplierService.getAll(status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierResponse>> getById(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Supplier retrieved successfully", supplierService.getById(id)));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierResponse>> update(
            @PathVariable @Positive Long id, @Valid @RequestBody SupplierUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Supplier updated successfully",
                supplierService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable @Positive Long id) {
        supplierService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.ok("Supplier deactivated successfully", null));
    }
}
