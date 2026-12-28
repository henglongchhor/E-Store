package org.example.product.service;

import org.example.brand.repository.BrandRepository;
import org.example.cart.repository.CartItemRepository;
import org.example.category.repository.CategoryRepository;
import org.example.common.exception.BadRequestException;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.order.repository.OrderItemRepository;
import org.example.product.entity.Product;
import org.example.product.entity.ProductVariant;
import org.example.product.mapper.ProductMapper;
import org.example.product.repository.ProductImageRepository;
import org.example.product.repository.ProductRepository;
import org.example.product.repository.ProductVariantRepository;
import org.example.purchase.repository.PurchaseItemRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceImplTest {

    @Test
    void deleteVariantCleansUpCartItemsAndInventoryBeforeDeletingVariant() {
        ProductRepository productRepository = mock(ProductRepository.class);
        ProductVariantRepository variantRepository = mock(ProductVariantRepository.class);
        InventoryRepository inventoryRepository = mock(InventoryRepository.class);
        CartItemRepository cartItemRepository = mock(CartItemRepository.class);
        OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
        PurchaseItemRepository purchaseItemRepository = mock(PurchaseItemRepository.class);
        StockAdjustmentRepository stockAdjustmentRepository = mock(StockAdjustmentRepository.class);

        ProductServiceImpl service = new ProductServiceImpl(
                productRepository, mock(ProductImageRepository.class), variantRepository,
                inventoryRepository, cartItemRepository, orderItemRepository,
                purchaseItemRepository, stockAdjustmentRepository,
                mock(CategoryRepository.class), mock(BrandRepository.class), mock(ProductMapper.class));

        ProductVariant variant = new ProductVariant();
        variant.setId(9L);
        variant.setSku("SKU-9");
        when(productRepository.existsById(2L)).thenReturn(true);
        when(variantRepository.findByIdAndProductId(9L, 2L)).thenReturn(Optional.of(variant));
        when(orderItemRepository.existsByVariantId(9L)).thenReturn(false);
        when(purchaseItemRepository.existsByVariantId(9L)).thenReturn(false);
        when(stockAdjustmentRepository.existsByVariantId(9L)).thenReturn(false);

        service.deleteVariant(2L, 9L);

        verify(cartItemRepository).deleteByVariantId(9L);
        verify(inventoryRepository).deleteByVariantId(9L);
        verify(variantRepository).delete(variant);
    }

    @Test
    void deleteProductRejectsWhenAnyVariantHasOrderHistory() {
        ProductRepository productRepository = mock(ProductRepository.class);
        OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
        ProductServiceImpl service = new ProductServiceImpl(
                productRepository, mock(ProductImageRepository.class), mock(ProductVariantRepository.class),
                mock(InventoryRepository.class), mock(CartItemRepository.class), orderItemRepository,
                mock(PurchaseItemRepository.class), mock(StockAdjustmentRepository.class),
                mock(CategoryRepository.class), mock(BrandRepository.class), mock(ProductMapper.class));

        Product product = new Product();
        product.setId(2L);
        ProductVariant variant = new ProductVariant();
        variant.setId(9L);
        variant.setSku("SKU-9");
        product.addVariant(variant);

        when(productRepository.findWithRelationsById(2L)).thenReturn(Optional.of(product));
        when(orderItemRepository.existsByVariantId(9L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> service.delete(2L));
    }
}
