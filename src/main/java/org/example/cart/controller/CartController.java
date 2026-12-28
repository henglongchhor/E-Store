package org.example.cart.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.cart.dto.request.CartItemRequest;
import org.example.cart.dto.response.CartResponse;
import org.example.cart.service.CartService;
import org.example.user.service.CurrentUserResolver;
import org.example.common.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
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

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@Validated
public class CartController {

    private final CartService cartService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<CartResponse>> getCart(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Cart retrieved successfully",
                cartService.getCart(currentUserResolver.resolve(authentication))));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            Authentication authentication, @Valid @RequestBody CartItemRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cart item added successfully",
                cartService.addItem(currentUserResolver.resolve(authentication), request)));
    }

    @PatchMapping("/items/{variantId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateItem(
            Authentication authentication,
            @PathVariable @Positive Long variantId,
            @RequestParam @Positive int quantity) {
        return ResponseEntity.ok(ApiResponse.ok("Cart item updated successfully",
                cartService.updateItem(currentUserResolver.resolve(authentication), variantId, quantity)));
    }

    @DeleteMapping("/items/{variantId}")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            Authentication authentication, @PathVariable @Positive Long variantId) {
        return ResponseEntity.ok(ApiResponse.ok("Cart item removed successfully",
                cartService.removeItem(currentUserResolver.resolve(authentication), variantId)));
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<CartResponse>> clearCart(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Cart cleared successfully",
                cartService.clearCart(currentUserResolver.resolve(authentication))));
    }
}
