package org.example.order.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import org.example.common.constant.ApiConstants;
import org.example.common.response.ApiResponse;
import org.example.order.dto.request.OrderCreateRequest;
import org.example.order.dto.request.OrderStatusUpdateRequest;
import org.example.order.dto.response.OrderResponse;
import org.example.order.service.OrderService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.ORDERS_ENDPOINT)
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<OrderResponse>> checkout(
            Authentication authentication, @Valid @RequestBody OrderCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Order placed successfully", orderService.checkout(currentUserResolver.resolve(authentication), request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getMine(
            Authentication authentication,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Orders retrieved successfully",
                orderService.getMine(currentUserResolver.resolve(authentication), pageRequest(page, size))));
    }

    @GetMapping("/me/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getMineById(
            Authentication authentication, @PathVariable @Positive Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok("Order retrieved successfully",
                orderService.getMineById(currentUserResolver.resolve(authentication), orderId)));
    }

    @PostMapping("/me/{orderId}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelMine(
            Authentication authentication, @PathVariable @Positive Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok("Order cancelled successfully",
                orderService.cancelMine(currentUserResolver.resolve(authentication), orderId)));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Orders retrieved successfully",
                orderService.getAll(pageRequest(page, size))));
    }

    @PatchMapping("/admin/{orderId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            Authentication authentication,
            @PathVariable @Positive Long orderId,
            @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Order status updated successfully",
                orderService.updateStatus(orderId, currentUserResolver.resolve(authentication), request)));
    }

    private PageRequest pageRequest(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
