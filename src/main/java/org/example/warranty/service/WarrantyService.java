package org.example.warranty.service;

import org.example.warranty.dto.WarrantyClaimRequest;
import org.example.warranty.dto.WarrantyResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.example.user.entity.User;

public interface WarrantyService {
    void createForOrder(Long orderId);
    void activateForOrder(Long orderId);
    void voidForOrder(Long orderId);
    Page<WarrantyResponse> getMine(User user, Pageable pageable);
    WarrantyResponse lookupMineBySerial(User user, String serial);
    Page<WarrantyResponse> getAll(Pageable pageable);
    WarrantyResponse assignSerial(User actor, Long id, String serial);
    WarrantyResponse claim(User user, Long id, WarrantyClaimRequest request);
    WarrantyResponse decideClaim(User actor, Long id, boolean approve, WarrantyClaimRequest request);
}
