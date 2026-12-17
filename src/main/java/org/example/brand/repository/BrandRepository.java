package org.example.brand.repository;

import org.example.brand.entity.Brand;
import org.example.brand.entity.BrandStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BrandRepository extends JpaRepository<Brand, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Page<Brand> findAllByStatus(BrandStatus status, Pageable pageable);

    Page<Brand> findByNameContainingIgnoreCase(String keyword, Pageable pageable);

    Page<Brand> findByNameContainingIgnoreCaseAndStatus(
            String keyword,
            BrandStatus status,
            Pageable pageable);
}
