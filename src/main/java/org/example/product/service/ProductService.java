package org.example.product.service;

import org.example.product.dto.request.ProductCreateRequest;
import org.example.product.dto.request.ProductImageCreateRequest;
import org.example.product.dto.request.ProductImageUpdateRequest;
import org.example.product.dto.request.ProductUpdateRequest;
import org.example.product.dto.request.ProductVariantCreateRequest;
import org.example.product.dto.request.ProductVariantUpdateRequest;
import org.example.product.dto.response.ProductImageResponse;
import org.example.product.dto.response.ProductResponse;
import org.example.product.dto.response.ProductVariantResponse;
import org.example.product.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {

    ProductResponse create(ProductCreateRequest request);

    ProductResponse getById(Long id);

    Page<ProductResponse> getAll(
            String keyword,
            Long categoryId,
            Long brandId,
            ProductStatus status,
            Pageable pageable);

    Page<ProductResponse> getByCategory(Long categoryId, Pageable pageable);

    Page<ProductResponse> getByBrand(Long brandId, Pageable pageable);

    ProductResponse update(Long id, ProductUpdateRequest request);

    void delete(Long id);

    List<ProductImageResponse> getImages(Long productId);

    ProductImageResponse addImage(Long productId, ProductImageCreateRequest request);

    ProductImageResponse updateImage(Long productId, Long imageId, ProductImageUpdateRequest request);

    void deleteImage(Long productId, Long imageId);

    List<ProductVariantResponse> getVariants(Long productId);

    ProductVariantResponse addVariant(Long productId, ProductVariantCreateRequest request);

    ProductVariantResponse updateVariant(Long productId, Long variantId, ProductVariantUpdateRequest request);

    void deleteVariant(Long productId, Long variantId);
}
