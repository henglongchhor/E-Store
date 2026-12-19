package org.example.warranty.service;

import org.example.warranty.dto.WarrantyClaimRequest;
import org.example.warranty.dto.WarrantyResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WarrantyService {
    void createForOrder(Long orderId);
    void activateForOrder(Long orderId);
    Page<WarrantyResponse> getMine(String email, Pageable pageable);
    WarrantyResponse lookupMineBySerial(String email, String serial);
    Page<WarrantyResponse> getAll(Pageable pageable);
    WarrantyResponse assignSerial(String actor, Long id, String serial);
    WarrantyResponse claim(String email, Long id, WarrantyClaimRequest request);
    WarrantyResponse decideClaim(String actor, Long id, boolean approve, WarrantyClaimRequest request);
}
