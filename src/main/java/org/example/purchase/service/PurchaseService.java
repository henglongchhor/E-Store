package org.example.purchase.service;

import org.example.purchase.dto.request.PurchaseCreateRequest;
import org.example.purchase.dto.response.PurchaseResponse;

import java.util.List;

public interface PurchaseService {
    PurchaseResponse receive(String actorEmail, PurchaseCreateRequest request);

    List<PurchaseResponse> getAll();
}
