package org.example.category.service;

import org.example.category.dto.request.CategoryCreateRequest;
import org.example.category.dto.request.CategoryUpdateRequest;
import org.example.category.dto.response.CategoryResponse;
import org.example.category.entity.CategoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CategoryService {

    CategoryResponse create(CategoryCreateRequest request);

    CategoryResponse getById(Long id);

    Page<CategoryResponse> getAll(String keyword, CategoryStatus status, Pageable pageable);

    CategoryResponse update(Long id, CategoryUpdateRequest request);

    void delete(Long id);

}
