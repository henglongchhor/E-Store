package org.example.purchase.service;

import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.audit.service.AuditLogService;
import org.example.common.exception.DuplicateResourceException;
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
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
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
        AuditLogService auditLogService = mock(AuditLogService.class);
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
        when(supplierRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(supplier));
        when(purchaseRepository.findByIdempotencyKey("receipt-1")).thenAnswer(invocation -> Optional.empty());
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
                adjustmentRepository, auditLogService);

        var response = service.receive(admin, request, "receipt-1");

        assertEquals(7, inventory.getQuantity());
        assertEquals(new BigDecimal("25.00"), product.getCostPrice());
        assertEquals(new BigDecimal("75.00"), response.getTotalAmount());
        var savedPurchase = org.mockito.ArgumentCaptor.forClass(Purchase.class);
        verify(purchaseRepository).saveAndFlush(savedPurchase.capture());
        assertEquals(admin, savedPurchase.getValue().getCreatedBy());
        var adjustment = org.mockito.ArgumentCaptor.forClass(
                org.example.inventory.entity.StockAdjustment.class);
        verify(adjustmentRepository).save(adjustment.capture());
        assertEquals(admin, adjustment.getValue().getCreatedBy());
        verify(auditLogService).record("admin@example.com", "PURCHASE_RECEIVED", "Purchase",
                savedPurchase.getValue().getId(), savedPurchase.getValue().getPurchaseNumber());
    }

    @Test
    void retryWithSameKeyAndPayloadReturnsOriginalReceiptWithoutReceivingStockAgain() {
        PurchaseRepository purchaseRepository = mock(PurchaseRepository.class);
        SupplierRepository supplierRepository = mock(SupplierRepository.class);
        ProductVariantRepository variantRepository = mock(ProductVariantRepository.class);
        InventoryRepository inventoryRepository = mock(InventoryRepository.class);
        StockAdjustmentRepository adjustmentRepository = mock(StockAdjustmentRepository.class);
        AuditLogService auditLogService = mock(AuditLogService.class);
        Supplier supplier = new Supplier();
        supplier.setName("Supplier");
        supplier.setStatus(org.example.supplier.entity.SupplierStatus.ACTIVE);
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
        when(supplierRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(supplier));
        when(variantRepository.findById(8L)).thenReturn(Optional.of(variant));
        when(inventoryRepository.findByVariantIdForUpdate(8L)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(inventory)).thenReturn(inventory);

        PurchaseCreateRequest request = request(3);
        AtomicReference<Purchase> storedPurchase = new AtomicReference<>();
        when(purchaseRepository.findByIdempotencyKey("receipt-1"))
                .thenAnswer(invocation -> Optional.<Purchase>ofNullable(storedPurchase.get()));
        when(purchaseRepository.saveAndFlush(any(Purchase.class))).thenAnswer(invocation -> {
            Purchase purchase = invocation.getArgument(0);
            purchase.setId(14L);
            storedPurchase.set(purchase);
            return purchase;
        });
        PurchaseServiceImpl service = new PurchaseServiceImpl(
                purchaseRepository, supplierRepository, variantRepository, inventoryRepository,
                adjustmentRepository, auditLogService);

        var original = service.receive(admin, request, "receipt-1");
        var retried = service.receive(admin, request, "receipt-1");

        assertEquals(original.getPurchaseNumber(), retried.getPurchaseNumber());
        assertEquals(7, inventory.getQuantity());
        verify(purchaseRepository, times(1)).saveAndFlush(any(Purchase.class));
        verify(adjustmentRepository, times(1)).save(any());
        verify(auditLogService, times(1)).record(
                "admin@example.com", "PURCHASE_RECEIVED", "Purchase", 14L, original.getPurchaseNumber());
    }

    @Test
    void retryWithSameKeyAndDifferentPayloadIsRejected() {
        PurchaseRepository purchaseRepository = mock(PurchaseRepository.class);
        Supplier supplier = new Supplier();
        supplier.setName("Supplier");
        supplier.setStatus(org.example.supplier.entity.SupplierStatus.ACTIVE);
        User admin = new User();
        Product product = new Product();
        ProductVariant variant = new ProductVariant();
        variant.setId(8L);
        variant.setSku("PHONE-01");
        variant.setProduct(product);
        Inventory inventory = new Inventory();
        inventory.setVariant(variant);
        AtomicInteger lookupCount = new AtomicInteger();
        when(purchaseRepository.findByIdempotencyKey("receipt-1")).thenAnswer(invocation ->
                lookupCount.getAndIncrement() == 0
                        ? Optional.empty()
                        : Optional.of(existingPurchase("different-fingerprint")));
        SupplierRepository supplierRepository = mock(SupplierRepository.class);
        when(supplierRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(supplier));
        PurchaseServiceImpl service = new PurchaseServiceImpl(
                purchaseRepository, supplierRepository, mock(ProductVariantRepository.class),
                mock(InventoryRepository.class), mock(StockAdjustmentRepository.class),
                mock(AuditLogService.class));

        assertThrows(DuplicateResourceException.class,
                () -> service.receive(admin, request(3), "receipt-1"));
    }

    private PurchaseCreateRequest request(int quantity) {
        PurchaseItemRequest item = new PurchaseItemRequest();
        item.setVariantId(8L);
        item.setQuantity(quantity);
        item.setCostPrice(new BigDecimal("25.00"));
        PurchaseCreateRequest request = new PurchaseCreateRequest();
        request.setSupplierId(2L);
        request.setItems(List.of(item));
        return request;
    }

    private Purchase existingPurchase(String fingerprint) {
        Purchase purchase = new Purchase();
        purchase.setIdempotencyKey("receipt-1");
        purchase.setRequestFingerprint(fingerprint);
        return purchase;
    }
}
