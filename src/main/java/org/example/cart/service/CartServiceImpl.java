package org.example.cart.service;

import lombok.RequiredArgsConstructor;
import org.example.cart.dto.request.CartItemRequest;
import org.example.cart.dto.response.CartLineResponse;
import org.example.cart.dto.response.CartResponse;
import org.example.cart.entity.Cart;
import org.example.cart.entity.CartItem;
import org.example.cart.repository.CartItemRepository;
import org.example.cart.repository.CartRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.product.entity.ProductStatus;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductVariantRepository;
import org.example.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;

    @Override
    public CartResponse getCart(String email) {
        return cartRepository.findByUserEmailIgnoreCase(email)
                .map(this::toResponse)
                .orElseGet(() -> CartResponse.builder()
                        .items(new ArrayList<>()).subtotal(BigDecimal.ZERO).totalQuantity(0).build());
    }

    @Override
    @Transactional
    public CartResponse addItem(String email, CartItemRequest request) {
        ProductVariant variant = loadAvailableVariant(request.getVariantId());
        Cart cart = loadOrCreateCart(email);
        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId())
                .orElseGet(() -> {
                    CartItem created = new CartItem();
                    created.setVariant(variant);
                    created.setQuantity(0);
                    cart.addItem(created);
                    return created;
                });
        try {
            item.setQuantity(Math.addExact(item.getQuantity(), request.getQuantity()));
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Cart item quantity is out of range");
        }
        cartRepository.save(cart);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateItem(String email, Long variantId, int quantity) {
        if (quantity < 1) {
            throw new BadRequestException("Cart item quantity must be greater than zero");
        }
        Cart cart = loadCart(email);
        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variantId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", "variantId", variantId));
        item.setQuantity(quantity);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse removeItem(String email, Long variantId) {
        Cart cart = loadCart(email);
        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variantId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", "variantId", variantId));
        cart.removeItem(item);
        return toResponse(cart);
    }

    private Cart loadOrCreateCart(String email) {
        return cartRepository.findByUserEmailIgnoreCase(email).orElseGet(() -> {
            var user = userRepository.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
            Cart cart = new Cart();
            cart.setUser(user);
            return cartRepository.save(cart);
        });
    }

    private Cart loadCart(String email) {
        return cartRepository.findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", "user", email));
    }

    private ProductVariant loadAvailableVariant(Long variantId) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductVariant", "id", variantId));
        if (variant.getStatus() != ProductStatus.ACTIVE || variant.getProduct().getStatus() != ProductStatus.ACTIVE) {
            throw new BadRequestException("Product variant is not available");
        }
        return variant;
    }

    private CartResponse toResponse(Cart cart) {
        var lines = cart.getItems().stream().map(item -> CartLineResponse.builder()
                .variantId(item.getVariant().getId())
                .sku(item.getVariant().getSku())
                .productName(item.getVariant().getProduct().getName())
                .color(item.getVariant().getColor())
                .storage(item.getVariant().getStorage())
                .quantity(item.getQuantity())
                .unitPrice(item.getVariant().getPrice())
                .lineTotal(item.getVariant().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .build()).toList();
        BigDecimal subtotal = lines.stream().map(CartLineResponse::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int quantity = lines.stream().mapToInt(CartLineResponse::getQuantity).sum();
        return CartResponse.builder().id(cart.getId()).items(lines).subtotal(subtotal).totalQuantity(quantity).build();
    }
}
