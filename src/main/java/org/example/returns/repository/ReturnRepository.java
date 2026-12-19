package org.example.returns.repository;

import org.example.returns.entity.Return;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ReturnRepository extends JpaRepository<Return, Long> {
    Page<Return> findByUserEmailIgnoreCase(String email, Pageable pageable);
    Optional<Return> findByIdAndUserEmailIgnoreCase(Long id, String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Return r where r.id = :id")
    Optional<Return> findByIdForUpdate(@Param("id") Long id);
}
