package org.example.product.repository;

import org.example.product.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    List<ProductVariant> findByProductIdOrderByIdAsc(Long productId);

    Optional<ProductVariant> findByIdAndProductId(Long id, Long productId);

    @Query("select v from ProductVariant v where not exists " +
            "(select i.id from Inventory i where i.variant = v)")
    List<ProductVariant> findVariantsWithoutInventory();
}
