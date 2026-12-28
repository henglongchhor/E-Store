package org.example.inventory.repository;

import org.example.inventory.entity.StockAdjustment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockAdjustmentRepository extends JpaRepository<StockAdjustment, Long> {
    @EntityGraph(attributePaths = {"variant", "variant.product", "createdBy"})
    List<StockAdjustment> findTop100ByOrderByCreatedAtDesc();

    boolean existsByVariantId(Long variantId);
}
