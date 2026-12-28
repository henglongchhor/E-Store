package org.example.cart.service;

import org.example.cart.dto.request.CartItemRequest;
import org.example.cart.dto.response.CartResponse;
import org.example.user.entity.User;

public interface CartService {
    CartResponse getCart(User user);

    CartResponse addItem(User user, CartItemRequest request);

    CartResponse updateItem(User user, Long variantId, int quantity);

    CartResponse removeItem(User user, Long variantId);

    CartResponse clearCart(User user);
}
