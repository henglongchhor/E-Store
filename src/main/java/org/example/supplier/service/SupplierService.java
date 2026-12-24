package org.example.supplier.service;

import org.example.supplier.dto.request.SupplierCreateRequest;
import org.example.supplier.dto.request.SupplierUpdateRequest;
import org.example.supplier.dto.response.SupplierResponse;
import org.example.supplier.entity.SupplierStatus;

import java.util.List;

public interface SupplierService {
    SupplierResponse create(SupplierCreateRequest request);

    List<SupplierResponse> getAll(SupplierStatus status);

    SupplierResponse getById(Long id);

    SupplierResponse update(Long id, SupplierUpdateRequest request);

    void deactivate(Long id);
}
