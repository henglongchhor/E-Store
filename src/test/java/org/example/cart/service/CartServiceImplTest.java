package org.example.cart.service;

import org.example.cart.dto.request.CartItemRequest;
import org.example.cart.entity.Cart;
import org.example.cart.entity.CartItem;
import org.example.cart.repository.CartItemRepository;
import org.example.cart.repository.CartRepository;
import org.example.common.exception.BadRequestException;
import org.example.product.entity.Product;
import org.example.product.entity.ProductStatus;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductVariantRepository;
import org.example.user.entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CartServiceImplTest {

    @Test
    void addItemComputesSubtotalAndClearsCartCleanly() {
        CartRepository cartRepository = mock(CartRepository.class);
        CartItemRepository cartItemRepository = mock(CartItemRepository.class);
        ProductVariantRepository variantRepository = mock(ProductVariantRepository.class);
        CartServiceImpl service = new CartServiceImpl(cartRepository, cartItemRepository, variantRepository);

        User user = new User();
        user.setId(5L);
        Product product = new Product();
        product.setName("Laptop");
        product.setStatus(ProductStatus.ACTIVE);
        ProductVariant variant = new ProductVariant();
        variant.setId(9L);
        variant.setSku("LAP-16");
        variant.setPrice(new BigDecimal("1200.00"));
        variant.setStatus(ProductStatus.ACTIVE);
        variant.setProduct(product);

        Cart cart = new Cart();
        cart.setId(20L);
        cart.setUser(user);

        when(variantRepository.findById(9L)).thenReturn(Optional.of(variant));
        when(cartRepository.findByUserId(5L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantId(20L, 9L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

        CartItemRequest req = new CartItemRequest();
        req.setVariantId(9L);
        req.setQuantity(2);

        var added = service.addItem(user, req);
        assertEquals(2, added.getTotalQuantity());
        assertEquals(new BigDecimal("2400.00"), added.getSubtotal());

        var cleared = service.clearCart(user);
        assertEquals(0, cleared.getTotalQuantity());
        assertEquals(BigDecimal.ZERO, cleared.getSubtotal());
    }

    @Test
    void updateItemRejectsInactiveVariant() {
        CartRepository cartRepository = mock(CartRepository.class);
        CartItemRepository cartItemRepository = mock(CartItemRepository.class);
        CartServiceImpl service = new CartServiceImpl(
                cartRepository, cartItemRepository, mock(ProductVariantRepository.class));

        User user = new User();
        user.setId(5L);
        Product product = new Product();
        product.setStatus(ProductStatus.ACTIVE);
        ProductVariant variant = new ProductVariant();
        variant.setId(9L);
        variant.setStatus(ProductStatus.INACTIVE);
        variant.setProduct(product);

        Cart cart = new Cart();
        cart.setId(20L);
        cart.setUser(user);
        CartItem item = new CartItem();
        item.setVariant(variant);
        item.setQuantity(1);
        cart.addItem(item);

        when(cartRepository.findByUserId(5L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndVariantId(20L, 9L)).thenReturn(Optional.of(item));

        assertThrows(BadRequestException.class, () -> service.updateItem(user, 9L, 3));
    }
}
