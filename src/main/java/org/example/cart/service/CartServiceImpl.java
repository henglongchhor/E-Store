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
import org.example.user.entity.User;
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
    @Override
    public CartResponse getCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .map(this::toResponse)
                .orElseGet(() -> CartResponse.builder()
                        .items(new ArrayList<>()).subtotal(BigDecimal.ZERO).totalQuantity(0).build());
    }

    @Override
    @Transactional
    public CartResponse addItem(User user, CartItemRequest request) {
        ProductVariant variant = loadAvailableVariant(request.getVariantId());
        Cart cart = loadOrCreateCart(user);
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
    public CartResponse updateItem(User user, Long variantId, int quantity) {
        if (quantity < 1) {
            throw new BadRequestException("Cart item quantity must be greater than zero");
        }
        Cart cart = loadCart(user);
        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variantId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", "variantId", variantId));
        ProductVariant variant = item.getVariant();
        if (variant.getStatus() != ProductStatus.ACTIVE || variant.getProduct().getStatus() != ProductStatus.ACTIVE) {
            throw new BadRequestException("Product variant is not available");
        }
        item.setQuantity(quantity);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse removeItem(User user, Long variantId) {
        Cart cart = loadCart(user);
        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variantId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", "variantId", variantId));
        cart.removeItem(item);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse clearCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .map(cart -> {
                    cart.getItems().clear();
                    return toResponse(cartRepository.save(cart));
                })
                .orElseGet(() -> CartResponse.builder()
                        .items(new ArrayList<>()).subtotal(BigDecimal.ZERO).totalQuantity(0).build());
    }

    private Cart loadOrCreateCart(User user) {
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setUser(user);
            return cartRepository.save(cart);
        });
    }

    private Cart loadCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart", "user", user.getId()));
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
