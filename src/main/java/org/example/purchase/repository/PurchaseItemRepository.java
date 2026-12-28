package org.example.purchase.repository;

import org.example.purchase.entity.PurchaseItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseItemRepository extends JpaRepository<PurchaseItem, Long> {
    boolean existsByVariantId(Long variantId);
}
