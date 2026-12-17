package org.example.product.repository;

import org.example.product.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    List<ProductVariant> findByProductIdOrderByIdAsc(Long productId);

    Optional<ProductVariant> findByIdAndProductId(Long id, Long productId);
}
