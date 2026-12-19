package org.example.warranty.repository;

import org.example.warranty.entity.Warranty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WarrantyRepository extends JpaRepository<Warranty, Long> {
    List<Warranty> findByOrderId(Long orderId);
    Page<Warranty> findByUserEmailIgnoreCase(String email, Pageable pageable);
    Optional<Warranty> findByIdAndUserEmailIgnoreCase(Long id, String email);
    Optional<Warranty> findBySerialNumberIgnoreCaseAndUserEmailIgnoreCase(String serial, String email);
    Optional<Warranty> findBySerialNumberIgnoreCase(String serial);
}
