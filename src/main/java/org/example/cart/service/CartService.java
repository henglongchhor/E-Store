package org.example.cart.service;

import org.example.cart.dto.request.CartItemRequest;
import org.example.cart.dto.response.CartResponse;

public interface CartService {
    CartResponse getCart(String email);

    CartResponse addItem(String email, CartItemRequest request);

    CartResponse updateItem(String email, Long variantId, int quantity);

    CartResponse removeItem(String email, Long variantId);
}
