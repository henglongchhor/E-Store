package org.example.purchase.repository;

import org.example.purchase.entity.Purchase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    @EntityGraph(attributePaths = {"supplier", "createdBy", "items", "items.variant", "items.variant.product"})
    List<Purchase> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"supplier", "createdBy", "items", "items.variant", "items.variant.product"})
    Optional<Purchase> findByIdempotencyKey(String idempotencyKey);
}
