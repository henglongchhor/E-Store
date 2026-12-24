package org.example.supplier.service;

import lombok.RequiredArgsConstructor;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.supplier.dto.request.SupplierCreateRequest;
import org.example.supplier.dto.request.SupplierUpdateRequest;
import org.example.supplier.dto.response.SupplierResponse;
import org.example.supplier.entity.Supplier;
import org.example.supplier.entity.SupplierStatus;
import org.example.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;

    @Override
    @Transactional
    public SupplierResponse create(SupplierCreateRequest request) {
        Supplier supplier = new Supplier();
        supplier.setName(request.getName().trim());
        supplier.setPhone(trimToNull(request.getPhone()));
        supplier.setEmail(trimToNull(request.getEmail()));
        supplier.setAddress(trimToNull(request.getAddress()));
        return SupplierResponse.from(supplierRepository.save(supplier));
    }

    @Override
    public List<SupplierResponse> getAll(SupplierStatus status) {
        List<Supplier> suppliers = status == null
                ? supplierRepository.findAllByOrderByNameAsc()
                : supplierRepository.findByStatusOrderByNameAsc(status);
        return suppliers.stream().map(SupplierResponse::from).toList();
    }

    @Override
    public SupplierResponse getById(Long id) {
        return SupplierResponse.from(loadSupplier(id));
    }

    @Override
    @Transactional
    public SupplierResponse update(Long id, SupplierUpdateRequest request) {
        Supplier supplier = loadSupplier(id);
        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new BadRequestException("Supplier name must not be blank");
            }
            supplier.setName(request.getName().trim());
        }
        if (request.getPhone() != null) {
            supplier.setPhone(trimToNull(request.getPhone()));
        }
        if (request.getEmail() != null) {
            supplier.setEmail(trimToNull(request.getEmail()));
        }
        if (request.getAddress() != null) {
            supplier.setAddress(trimToNull(request.getAddress()));
        }
        if (request.getStatus() != null) {
            supplier.setStatus(request.getStatus());
        }
        return SupplierResponse.from(supplierRepository.save(supplier));
    }

    @Override
    @Transactional
    public void deactivate(Long id) {
        Supplier supplier = loadSupplier(id);
        supplier.setStatus(SupplierStatus.INACTIVE);
        supplierRepository.save(supplier);
    }

    private Supplier loadSupplier(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
