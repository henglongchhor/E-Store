package org.example.inventory.service;

import org.example.inventory.dto.request.StockAdjustmentRequest;
import org.example.inventory.entity.Inventory;
import org.example.inventory.entity.StockAdjustmentType;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.product.entity.Product;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductVariantRepository;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryServiceImplTest {

    @Test
    void increaseAdjustmentUpdatesQuantityAndWritesAuditRecord() {
        InventoryRepository inventoryRepository = mock(InventoryRepository.class);
        StockAdjustmentRepository adjustmentRepository = mock(StockAdjustmentRepository.class);
        ProductVariantRepository variantRepository = mock(ProductVariantRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        ProductVariant variant = new ProductVariant();
        variant.setId(4L);
        Product product = new Product();
        product.setName("Test product");
        variant.setProduct(product);
        Inventory inventory = new Inventory();
        inventory.setVariant(variant);
        inventory.setQuantity(6);
        User user = new User();
        user.setEmail("admin@example.com");
        when(variantRepository.findById(4L)).thenReturn(Optional.of(variant));
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(user));
        when(inventoryRepository.findByVariantIdForUpdate(4L)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(inventory)).thenReturn(inventory);

        StockAdjustmentRequest request = new StockAdjustmentRequest();
        request.setVariantId(4L);
        request.setQuantity(3);
        request.setType(StockAdjustmentType.INCREASE);

        var response = new InventoryServiceImpl(
                inventoryRepository, adjustmentRepository, variantRepository, userRepository)
                .adjust("admin@example.com", request);

        assertEquals(9, response.getQuantity());
        verify(adjustmentRepository).save(any());
    }
}
