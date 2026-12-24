package org.example.supplier.repository;

import org.example.supplier.entity.Supplier;
import org.example.supplier.entity.SupplierStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findAllByOrderByNameAsc();

    List<Supplier> findByStatusOrderByNameAsc(SupplierStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select supplier from Supplier supplier where supplier.id = :id")
    java.util.Optional<Supplier> findByIdForUpdate(@Param("id") Long id);
}
