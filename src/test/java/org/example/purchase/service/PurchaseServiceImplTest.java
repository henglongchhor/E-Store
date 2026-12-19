package org.example.purchase.service;

import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.product.entity.Product;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductVariantRepository;
import org.example.purchase.dto.request.PurchaseCreateRequest;
import org.example.purchase.dto.request.PurchaseItemRequest;
import org.example.purchase.entity.Purchase;
import org.example.purchase.repository.PurchaseRepository;
import org.example.supplier.entity.Supplier;
import org.example.supplier.repository.SupplierRepository;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PurchaseServiceImplTest {

    @Test
    void receivingPurchaseIncreasesStockAndUpdatesCost() {
        PurchaseRepository purchaseRepository = mock(PurchaseRepository.class);
        SupplierRepository supplierRepository = mock(SupplierRepository.class);
        ProductVariantRepository variantRepository = mock(ProductVariantRepository.class);
        InventoryRepository inventoryRepository = mock(InventoryRepository.class);
        StockAdjustmentRepository adjustmentRepository = mock(StockAdjustmentRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        Supplier supplier = new Supplier();
        supplier.setName("Supplier");
        User admin = new User();
        admin.setEmail("admin@example.com");
        Product product = new Product();
        product.setName("Phone");
        ProductVariant variant = new ProductVariant();
        variant.setId(8L);
        variant.setSku("PHONE-01");
        variant.setProduct(product);
        Inventory inventory = new Inventory();
        inventory.setVariant(variant);
        inventory.setQuantity(4);
        when(supplierRepository.findById(2L)).thenReturn(Optional.of(supplier));
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(admin));
        when(variantRepository.findById(8L)).thenReturn(Optional.of(variant));
        when(inventoryRepository.findByVariantIdForUpdate(8L)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(inventory)).thenReturn(inventory);
        when(purchaseRepository.saveAndFlush(any(Purchase.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PurchaseItemRequest item = new PurchaseItemRequest();
        item.setVariantId(8L);
        item.setQuantity(3);
        item.setCostPrice(new BigDecimal("25.00"));
        PurchaseCreateRequest request = new PurchaseCreateRequest();
        request.setSupplierId(2L);
        request.setItems(List.of(item));
        PurchaseServiceImpl service = new PurchaseServiceImpl(
                purchaseRepository, supplierRepository, variantRepository, inventoryRepository,
                adjustmentRepository, userRepository);

        var response = service.receive("admin@example.com", request);

        assertEquals(7, inventory.getQuantity());
        assertEquals(new BigDecimal("25.00"), product.getCostPrice());
        assertEquals(new BigDecimal("75.00"), response.getTotalAmount());
        verify(adjustmentRepository).save(any());
    }
}
