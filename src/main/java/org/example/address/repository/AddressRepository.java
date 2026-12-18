package org.example.address.repository;

import org.example.address.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserEmailIgnoreCaseOrderByIsDefaultDescIdAsc(String email);

    Optional<Address> findByIdAndUserEmailIgnoreCase(Long id, String email);

    boolean existsByUserId(Long userId);
}
