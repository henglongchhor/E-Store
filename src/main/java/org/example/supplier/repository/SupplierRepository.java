package org.example.supplier.repository;

import org.example.supplier.entity.Supplier;
import org.example.supplier.entity.SupplierStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findAllByOrderByNameAsc();

    List<Supplier> findByStatusOrderByNameAsc(SupplierStatus status);
}
