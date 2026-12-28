package org.example.brand.service;

import lombok.RequiredArgsConstructor;
import org.example.brand.dto.request.BrandCreateRequest;
import org.example.brand.dto.request.BrandUpdateRequest;
import org.example.brand.dto.response.BrandResponse;
import org.example.brand.entity.Brand;
import org.example.brand.entity.BrandStatus;
import org.example.brand.mapper.BrandMapper;
import org.example.brand.repository.BrandRepository;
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
public class BrandServiceImpl implements BrandService {

    private final BrandRepository brandRepository;
    private final BrandMapper brandMapper;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public BrandResponse create(BrandCreateRequest request) {
        String normalizedName = request.getName().trim();
        if (brandRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Brand", "name", normalizedName);
        }

        Brand saved = brandRepository.save(brandMapper.toEntity(request));
        return brandMapper.toResponse(saved);
    }

    @Override
    public BrandResponse getById(Long id) {
        return brandMapper.toResponse(loadBrand(id));
    }

    @Override
    public Page<BrandResponse> getAll(String keyword, BrandStatus status, Pageable pageable) {
        String search = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
        Page<Brand> brands;
        if (search != null && status != null) {
            brands = brandRepository.findByNameContainingIgnoreCaseAndStatus(search, status, pageable);
        } else if (search != null) {
            brands = brandRepository.findByNameContainingIgnoreCase(search, pageable);
        } else if (status != null) {
            brands = brandRepository.findAllByStatus(status, pageable);
        } else {
            brands = brandRepository.findAll(pageable);
        }
        return brands.map(brandMapper::toResponse);
    }

    @Override
    @Transactional
    public BrandResponse update(Long id, BrandUpdateRequest request) {
        Brand brand = loadBrand(id);

        if (request.getName() != null) {
            String normalizedName = request.getName().trim();
            if (normalizedName.isEmpty()) {
                throw new BadRequestException("Brand name must not be blank");
            }
            if (brandRepository.existsByNameIgnoreCaseAndIdNot(normalizedName, id)) {
                throw new DuplicateResourceException("Brand", "name", normalizedName);
            }
        }

        brandMapper.updateEntity(brand, request);
        return brandMapper.toResponse(brandRepository.save(brand));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Brand brand = loadBrand(id);
        if (productRepository.existsByBrandId(id)) {
            throw new BadRequestException(
                    "Cannot delete brand because it is referenced by existing products; set status to INACTIVE instead");
        }
        brandRepository.delete(brand);
    }

    private Brand loadBrand(Long id) {
        return brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Brand", "id", id));
    }
}
