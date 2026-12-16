package org.example.category.repository;

import org.example.category.entity.Category;
import org.example.category.entity.CategoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Page<Category> findAllByStatus(CategoryStatus status, Pageable pageable);

    Page<Category> findByNameContainingIgnoreCase(String keyword, Pageable pageable);

    Page<Category> findByNameContainingIgnoreCaseAndStatus(
            String keyword,
            CategoryStatus status,
            Pageable pageable);
}
