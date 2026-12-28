package org.example.inventory.repository;

import jakarta.persistence.LockModeType;
import org.example.inventory.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    @Query("select i from Inventory i join fetch i.variant v join fetch v.product p order by p.name, v.sku")
    List<Inventory> findAllWithVariant();

    @Query("select i from Inventory i join fetch i.variant v join fetch v.product p " +
            "where i.quantity <= i.lowStockThreshold order by i.quantity, p.name")
    List<Inventory> findLowStock();

    @Query("select i from Inventory i join fetch i.variant v join fetch v.product p where v.id = :variantId")
    Optional<Inventory> findWithVariantByVariantId(@Param("variantId") Long variantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.variant.id = :variantId")
    Optional<Inventory> findByVariantIdForUpdate(@Param("variantId") Long variantId);

    Optional<Inventory> findByVariantId(Long variantId);

    void deleteByVariantId(Long variantId);
}
