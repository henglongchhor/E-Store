package org.example.brand.service;

import org.example.brand.dto.request.BrandCreateRequest;
import org.example.brand.dto.request.BrandUpdateRequest;
import org.example.brand.dto.response.BrandResponse;
import org.example.brand.entity.BrandStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BrandService {

    BrandResponse create(BrandCreateRequest request);

    BrandResponse getById(Long id);

    Page<BrandResponse> getAll(String keyword, BrandStatus status, Pageable pageable);

    BrandResponse update(Long id, BrandUpdateRequest request);

    void delete(Long id);
}
