package org.example.category.service;

import lombok.RequiredArgsConstructor;
import org.example.category.dto.request.CategoryCreateRequest;
import org.example.category.dto.request.CategoryUpdateRequest;
import org.example.category.dto.response.CategoryResponse;
import org.example.category.entity.Category;
import org.example.category.entity.CategoryStatus;
import org.example.category.mapper.CategoryMapper;
import org.example.category.repository.CategoryRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.product.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public CategoryResponse create(CategoryCreateRequest request) {
        String normalizedName = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Category", "name", normalizedName);
        }

        Category saved = categoryRepository.save(categoryMapper.toEntity(request));
        return categoryMapper.toResponse(saved);
    }

    @Override
    public CategoryResponse getById(Long id) {
        return categoryMapper.toResponse(loadCategory(id));
    }

    @Override
    public Page<CategoryResponse> getAll(String keyword, CategoryStatus status, Pageable pageable) {
        String search = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
        Page<Category> categories;
        if (search != null && status != null) {
            categories = categoryRepository.findByNameContainingIgnoreCaseAndStatus(search, status, pageable);
        } else if (search != null) {
            categories = categoryRepository.findByNameContainingIgnoreCase(search, pageable);
        } else if (status != null) {
            categories = categoryRepository.findAllByStatus(status, pageable);
        } else {
            categories = categoryRepository.findAll(pageable);
        }
        return categories.map(categoryMapper::toResponse);
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryUpdateRequest request) {
        Category category = loadCategory(id);

        if (request.getName() != null) {
            String normalizedName = request.getName().trim();
            if (normalizedName.isEmpty()) {
                throw new BadRequestException("Category name must not be blank");
            }
            if (categoryRepository.existsByNameIgnoreCaseAndIdNot(normalizedName, id)) {
                throw new DuplicateResourceException("Category", "name", normalizedName);
            }
        }

        categoryMapper.updateEntity(category, request);
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category category = loadCategory(id);
        if (productRepository.existsByCategoryId(id)) {
            throw new BadRequestException(
                    "Cannot delete category because it is referenced by existing products; set status to INACTIVE instead");
        }
        categoryRepository.delete(category);
    }

    private Category loadCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
    }
}
