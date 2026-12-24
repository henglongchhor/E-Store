package org.example.warranty.repository;

import org.example.warranty.entity.Warranty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WarrantyRepository extends JpaRepository<Warranty, Long> {
    List<Warranty> findByOrderId(Long orderId);
    Page<Warranty> findByUserId(Long userId, Pageable pageable);
    Optional<Warranty> findByIdAndUserId(Long id, Long userId);
    Optional<Warranty> findBySerialNumberIgnoreCaseAndUserId(String serial, Long userId);

    Optional<Warranty> findBySerialNumberIgnoreCase(String serial);
}
