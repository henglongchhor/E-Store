package org.example.product.repository;

import org.example.product.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findByProductIdOrderByIsPrimaryDescIdAsc(Long productId);

    Optional<ProductImage> findByIdAndProductId(Long id, Long productId);
}
