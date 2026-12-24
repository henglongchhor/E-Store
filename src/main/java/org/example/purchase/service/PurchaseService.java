package org.example.purchase.service;

import org.example.purchase.dto.request.PurchaseCreateRequest;
import org.example.purchase.dto.response.PurchaseResponse;
import org.example.user.entity.User;

import java.util.List;

public interface PurchaseService {
    PurchaseResponse receive(User actor, PurchaseCreateRequest request, String idempotencyKey);

    List<PurchaseResponse> getAll();
}
