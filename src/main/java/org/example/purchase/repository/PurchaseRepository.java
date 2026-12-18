package org.example.purchase.repository;

import org.example.purchase.entity.Purchase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    @EntityGraph(attributePaths = {"supplier", "createdBy", "items", "items.variant", "items.variant.product"})
    List<Purchase> findAllByOrderByCreatedAtDesc();
}
