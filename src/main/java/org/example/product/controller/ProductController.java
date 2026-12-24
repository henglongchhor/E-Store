package org.example.product.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.constant.ApiConstants;
import org.example.common.constant.AppConstants;
import org.example.common.exception.BadRequestException;
import org.example.common.response.ApiResponse;
import org.example.product.dto.request.ProductCreateRequest;
import org.example.product.dto.request.ProductImageCreateRequest;
import org.example.product.dto.request.ProductImageUpdateRequest;
import org.example.product.dto.request.ProductUpdateRequest;
import org.example.product.dto.request.ProductVariantCreateRequest;
import org.example.product.dto.request.ProductVariantUpdateRequest;
import org.example.product.dto.response.ProductImageResponse;
import org.example.product.dto.response.ProductResponse;
import org.example.product.dto.response.ProductVariantResponse;
import org.example.product.entity.ProductStatus;
import org.example.product.service.ProductService;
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

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping(ApiConstants.PRODUCTS_ENDPOINT)
@RequiredArgsConstructor
@Validated
public class ProductController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "sku", "costPrice", "price", "warrantyMonths", "status", "createdAt", "updatedAt");

    private final ProductService productService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> create(
            @Valid @RequestBody ProductCreateRequest request) {
        ProductResponse response = productService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Product created successfully", response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> getById(
            @PathVariable @Positive(message = "Product id must be positive") Long id) {
        ProductResponse response = productService.getById(id);
        return ResponseEntity.ok(ApiResponse.ok("Product retrieved successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getAll(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @Positive(message = "Category id must be positive") Long categoryId,
            @RequestParam(required = false) @Positive(message = "Brand id must be positive") Long brandId,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page number must be 0 or greater") int page,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 100, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_DIR) String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<ProductResponse> response = productService.getAll(keyword, categoryId, brandId, status, pageable);
        return ResponseEntity.ok(ApiResponse.ok("Products retrieved successfully", response));
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getByCategory(
            @PathVariable @Positive(message = "Category id must be positive") Long categoryId,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page number must be 0 or greater") int page,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 100, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_DIR) String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<ProductResponse> response = productService.getByCategory(categoryId, pageable);
        return ResponseEntity.ok(ApiResponse.ok("Products retrieved successfully", response));
    }

    @GetMapping("/brand/{brandId}")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getByBrand(
            @PathVariable @Positive(message = "Brand id must be positive") Long brandId,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page number must be 0 or greater") int page,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 100, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = AppConstants.DEFAULT_SORT_DIR) String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<ProductResponse> response = productService.getByBrand(brandId, pageable);
        return ResponseEntity.ok(ApiResponse.ok("Products retrieved successfully", response));
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> update(
            @PathVariable @Positive(message = "Product id must be positive") Long id,
            @Valid @RequestBody ProductUpdateRequest request) {
        ProductResponse response = productService.update(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Product updated successfully", response));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable @Positive(message = "Product id must be positive") Long id) {
        productService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Product deleted successfully", null));
    }

    @GetMapping("/{productId}/images")
    public ResponseEntity<ApiResponse<List<ProductImageResponse>>> getImages(
            @PathVariable @Positive(message = "Product id must be positive") Long productId) {
        List<ProductImageResponse> response = productService.getImages(productId);
        return ResponseEntity.ok(ApiResponse.ok("Product images retrieved successfully", response));
    }

    @PostMapping("/{productId}/images")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductImageResponse>> addImage(
            @PathVariable @Positive(message = "Product id must be positive") Long productId,
            @Valid @RequestBody ProductImageCreateRequest request) {
        ProductImageResponse response = productService.addImage(productId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Product image added successfully", response));
    }

    @RequestMapping(value = "/{productId}/images/{imageId}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductImageResponse>> updateImage(
            @PathVariable @Positive(message = "Product id must be positive") Long productId,
            @PathVariable @Positive(message = "Image id must be positive") Long imageId,
            @Valid @RequestBody ProductImageUpdateRequest request) {
        ProductImageResponse response = productService.updateImage(productId, imageId, request);
        return ResponseEntity.ok(ApiResponse.ok("Product image updated successfully", response));
    }

    @DeleteMapping("/{productId}/images/{imageId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteImage(
            @PathVariable @Positive(message = "Product id must be positive") Long productId,
            @PathVariable @Positive(message = "Image id must be positive") Long imageId) {
        productService.deleteImage(productId, imageId);
        return ResponseEntity.ok(ApiResponse.ok("Product image deleted successfully", null));
    }

    @GetMapping("/{productId}/variants")
    public ResponseEntity<ApiResponse<List<ProductVariantResponse>>> getVariants(
            @PathVariable @Positive(message = "Product id must be positive") Long productId) {
        List<ProductVariantResponse> response = productService.getVariants(productId);
        return ResponseEntity.ok(ApiResponse.ok("Product variants retrieved successfully", response));
    }

    @PostMapping("/{productId}/variants")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductVariantResponse>> addVariant(
            @PathVariable @Positive(message = "Product id must be positive") Long productId,
            @Valid @RequestBody ProductVariantCreateRequest request) {
        ProductVariantResponse response = productService.addVariant(productId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Product variant added successfully", response));
    }

    @RequestMapping(value = "/{productId}/variants/{variantId}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductVariantResponse>> updateVariant(
            @PathVariable @Positive(message = "Product id must be positive") Long productId,
            @PathVariable @Positive(message = "Variant id must be positive") Long variantId,
            @Valid @RequestBody ProductVariantUpdateRequest request) {
        ProductVariantResponse response = productService.updateVariant(productId, variantId, request);
        return ResponseEntity.ok(ApiResponse.ok("Product variant updated successfully", response));
    }

    @DeleteMapping("/{productId}/variants/{variantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteVariant(
            @PathVariable @Positive(message = "Product id must be positive") Long productId,
            @PathVariable @Positive(message = "Variant id must be positive") Long variantId) {
        productService.deleteVariant(productId, variantId);
        return ResponseEntity.ok(ApiResponse.ok("Product variant deleted successfully", null));
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        return PageRequest.of(page, size, resolveSort(sortBy, sortDir));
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
