package org.example.purchase.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.inventory.entity.Inventory;
import org.example.inventory.entity.StockAdjustment;
import org.example.inventory.entity.StockAdjustmentType;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductVariantRepository;
import org.example.purchase.dto.request.PurchaseCreateRequest;
import org.example.purchase.dto.request.PurchaseItemRequest;
import org.example.purchase.dto.response.PurchaseResponse;
import org.example.purchase.entity.Purchase;
import org.example.purchase.entity.PurchaseItem;
import org.example.purchase.repository.PurchaseRepository;
import org.example.supplier.entity.SupplierStatus;
import org.example.supplier.repository.SupplierRepository;
import org.example.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PurchaseServiceImpl implements PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final SupplierRepository supplierRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryRepository inventoryRepository;
    private final StockAdjustmentRepository adjustmentRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public PurchaseResponse receive(String actorEmail, PurchaseCreateRequest request) {
        var supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));
        if (supplier.getStatus() != SupplierStatus.ACTIVE) {
            throw new BadRequestException("Cannot receive stock from an inactive supplier");
        }
        var actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", actorEmail));
        if (request.getItems().stream().map(PurchaseItemRequest::getVariantId).distinct().count()
                != request.getItems().size()) {
            throw new BadRequestException("A product variant may only appear once per purchase");
        }

        Purchase purchase = new Purchase();
        purchase.setSupplier(supplier);
        purchase.setCreatedBy(actor);
        purchase.setPurchaseNumber("PO-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 12).toUpperCase());
        BigDecimal total = BigDecimal.ZERO;

        List<PurchaseItemRequest> items = request.getItems().stream()
                .sorted(Comparator.comparing(PurchaseItemRequest::getVariantId)).toList();
        for (PurchaseItemRequest requestItem : items) {
            ProductVariant variant = variantRepository.findById(requestItem.getVariantId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "ProductVariant", "id", requestItem.getVariantId()));
            Inventory inventory = inventoryRepository.findByVariantIdForUpdate(variant.getId())
                    .orElseGet(() -> {
                        Inventory created = new Inventory();
                        created.setVariant(variant);
                        return created;
                    });
            try {
                inventory.setQuantity(Math.addExact(inventory.getQuantity(), requestItem.getQuantity()));
            } catch (ArithmeticException ex) {
                throw new BadRequestException("Stock quantity is out of range for " + variant.getSku());
            }
            inventoryRepository.save(inventory);
            variant.getProduct().setCostPrice(requestItem.getCostPrice());

            BigDecimal lineTotal = requestItem.getCostPrice()
                    .multiply(BigDecimal.valueOf(requestItem.getQuantity()));
            if (lineTotal.precision() > 12) {
                throw new BadRequestException("Purchase item total exceeds the supported amount");
            }
            total = total.add(lineTotal);
            if (total.precision() > 12) {
                throw new BadRequestException("Purchase total exceeds the supported amount");
            }
            PurchaseItem purchaseItem = new PurchaseItem();
            purchaseItem.setVariant(variant);
            purchaseItem.setQuantity(requestItem.getQuantity());
            purchaseItem.setCostPrice(requestItem.getCostPrice());
            purchaseItem.setSubtotal(lineTotal);
            purchase.addItem(purchaseItem);

            StockAdjustment adjustment = new StockAdjustment();
            adjustment.setVariant(variant);
            adjustment.setCreatedBy(actor);
            adjustment.setType(StockAdjustmentType.PURCHASE);
            adjustment.setQuantity(requestItem.getQuantity());
            adjustment.setReason("Stock received from " + supplier.getName());
            adjustmentRepository.save(adjustment);
        }
        purchase.setTotalAmount(total);
        return PurchaseResponse.from(purchaseRepository.saveAndFlush(purchase));
    }

    @Override
    public List<PurchaseResponse> getAll() {
        return purchaseRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(PurchaseResponse::from).toList();
    }
}
