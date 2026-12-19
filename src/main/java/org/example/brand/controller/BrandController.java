package org.example.brand.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.brand.dto.request.BrandCreateRequest;
import org.example.brand.dto.request.BrandUpdateRequest;
import org.example.brand.dto.response.BrandResponse;
import org.example.brand.entity.BrandStatus;
import org.example.brand.service.BrandService;
import org.example.common.constant.ApiConstants;
import org.example.common.constant.AppConstants;
import org.example.common.exception.BadRequestException;
import org.example.common.response.ApiResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping(ApiConstants.BRANDS_ENDPOINT)
@RequiredArgsConstructor
@Validated
public class BrandController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "name", "status", "createdAt");

    private final BrandService brandService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BrandResponse>> create(
            @Valid @RequestBody BrandCreateRequest request) {
        BrandResponse response = brandService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Brand created successfully", response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BrandResponse>> getById(
            @PathVariable @Positive(message = "Brand id must be positive") Long id) {
        BrandResponse response = brandService.getById(id);
        return ResponseEntity.ok(ApiResponse.ok("Brand retrieved successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<BrandResponse>>> getAll(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) BrandStatus status,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page number must be 0 or greater") int page,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 100, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_DIR) String sortDir) {
        Pageable pageable = PageRequest.of(page, size, resolveSort(sortBy, sortDir));
        Page<BrandResponse> response = brandService.getAll(keyword, status, pageable);
        return ResponseEntity.ok(ApiResponse.ok("Brands retrieved successfully", response));
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BrandResponse>> update(
            @PathVariable @Positive(message = "Brand id must be positive") Long id,
            @Valid @RequestBody BrandUpdateRequest request) {
        BrandResponse response = brandService.update(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Brand updated successfully", response));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable @Positive(message = "Brand id must be positive") Long id) {
        brandService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Brand deleted successfully", null));
    }

    private Sort resolveSort(String sortBy, String sortDir) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new BadRequestException("Invalid sort field: " + sortBy);
        }

        Sort.Direction direction;
        if ("asc".equalsIgnoreCase(sortDir)) {
            direction = Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(sortDir)) {
            direction = Sort.Direction.DESC;
        } else {
            throw new BadRequestException("Invalid sort direction: " + sortDir);
        }

        return Sort.by(direction, sortBy);
    }
}
