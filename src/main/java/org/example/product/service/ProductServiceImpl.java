package org.example.product.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.example.brand.entity.Brand;
import org.example.brand.repository.BrandRepository;
import org.example.cart.repository.CartItemRepository;
import org.example.category.entity.Category;
import org.example.category.repository.CategoryRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.inventory.repository.StockAdjustmentRepository;
import org.example.order.repository.OrderItemRepository;
import org.example.product.dto.request.ProductCreateRequest;
import org.example.product.dto.request.ProductImageCreateRequest;
import org.example.product.dto.request.ProductImageUpdateRequest;
import org.example.product.dto.request.ProductUpdateRequest;
import org.example.product.dto.request.ProductVariantCreateRequest;
import org.example.product.dto.request.ProductVariantUpdateRequest;
import org.example.product.dto.response.ProductImageResponse;
import org.example.product.dto.response.ProductResponse;
import org.example.product.dto.response.ProductVariantResponse;
import org.example.product.entity.Product;
import org.example.product.entity.ProductImage;
import org.example.product.entity.ProductStatus;
import org.example.product.entity.ProductVariant;
import org.example.product.mapper.ProductMapper;
import org.example.product.repository.ProductImageRepository;
import org.example.product.repository.ProductRepository;
import org.example.product.repository.ProductVariantRepository;
import org.example.purchase.repository.PurchaseItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryRepository inventoryRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderItemRepository orderItemRepository;
    private final PurchaseItemRepository purchaseItemRepository;
    private final StockAdjustmentRepository stockAdjustmentRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        Category category = loadCategory(request.getCategoryId());
        Brand brand = loadBrand(request.getBrandId());

        String normalizedSku = request.getSku().trim();
        if (productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new DuplicateResourceException("Product", "sku", normalizedSku);
        }

        Product product = productMapper.toEntity(request, category, brand);

        attachInitialImages(product, request.getImages());
        attachInitialVariants(product, request.getVariants());

        Product saved = productRepository.save(product);
        saved.getVariants().forEach(this::ensureInventoryRecord);
        return productMapper.toResponse(saved);
    }

    @Override
    public ProductResponse getById(Long id) {
        return productMapper.toResponse(loadProduct(id));
    }

    @Override
    public Page<ProductResponse> getAll(
            String keyword,
            Long categoryId,
            Long brandId,
            ProductStatus status,
            Pageable pageable) {
        String search = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim().toLowerCase(Locale.ROOT);
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null) {
                String pattern = "%" + search + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("sku")), pattern)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (brandId != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), brandId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return productRepository.findAll(spec, pageable).map(productMapper::toResponse);
    }

    @Override
    public Page<ProductResponse> getByCategory(Long categoryId, Pageable pageable) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category", "id", categoryId);
        }
        return productRepository.findByCategoryId(categoryId, pageable).map(productMapper::toResponse);
    }

    @Override
    public Page<ProductResponse> getByBrand(Long brandId, Pageable pageable) {
        if (!brandRepository.existsById(brandId)) {
            throw new ResourceNotFoundException("Brand", "id", brandId);
        }
        return productRepository.findByBrandId(brandId, pageable).map(productMapper::toResponse);
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, ProductUpdateRequest request) {
        Product product = loadProduct(id);

        Category category = request.getCategoryId() != null ? loadCategory(request.getCategoryId()) : null;
        Brand brand = request.getBrandId() != null ? loadBrand(request.getBrandId()) : null;

        if (request.getName() != null && request.getName().trim().isEmpty()) {
            throw new BadRequestException("Product name must not be blank");
        }

        if (request.getSku() != null) {
            String normalizedSku = request.getSku().trim();
            if (normalizedSku.isEmpty()) {
                throw new BadRequestException("Product SKU must not be blank");
            }
            if (productRepository.existsBySkuIgnoreCaseAndIdNot(normalizedSku, id)) {
                throw new DuplicateResourceException("Product", "sku", normalizedSku);
            }
        }

        productMapper.updateEntity(product, request, category, brand);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = loadProduct(id);
        for (ProductVariant variant : product.getVariants()) {
            ensureVariantDeletable(variant);
        }
        for (ProductVariant variant : product.getVariants()) {
            cartItemRepository.deleteByVariantId(variant.getId());
            inventoryRepository.deleteByVariantId(variant.getId());
        }
        cartItemRepository.flush();
        inventoryRepository.flush();
        productRepository.delete(product);
    }

    @Override
    public List<ProductImageResponse> getImages(Long productId) {
        ensureProductExists(productId);
        return productImageRepository.findByProductIdOrderByIsPrimaryDescIdAsc(productId).stream()
                .map(productMapper::toImageResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductImageResponse addImage(Long productId, ProductImageCreateRequest request) {
        Product product = loadProduct(productId);

        if (Boolean.TRUE.equals(request.getIsPrimary())) {
            clearPrimaryImages(productId, null);
        }

        ProductImage image = productMapper.toImageEntity(request, product);
        return productMapper.toImageResponse(productImageRepository.save(image));
    }

    @Override
    @Transactional
    public ProductImageResponse updateImage(Long productId, Long imageId, ProductImageUpdateRequest request) {
        ensureProductExists(productId);
        ProductImage image = loadProductImage(productId, imageId);

        if (request.getImageUrl() != null && request.getImageUrl().trim().isEmpty()) {
            throw new BadRequestException("Image URL must not be blank");
        }

        if (Boolean.TRUE.equals(request.getIsPrimary())) {
            clearPrimaryImages(productId, imageId);
        }

        productMapper.updateImageEntity(image, request);
        return productMapper.toImageResponse(productImageRepository.save(image));
    }

    @Override
    @Transactional
    public void deleteImage(Long productId, Long imageId) {
        ensureProductExists(productId);
        ProductImage image = loadProductImage(productId, imageId);
        productImageRepository.delete(image);
    }

    @Override
    public List<ProductVariantResponse> getVariants(Long productId) {
        ensureProductExists(productId);
        return productVariantRepository.findByProductIdOrderByIdAsc(productId).stream()
                .map(productMapper::toVariantResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProductVariantResponse addVariant(Long productId, ProductVariantCreateRequest request) {
        Product product = loadProduct(productId);

        String normalizedSku = request.getSku().trim();
        if (productVariantRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new DuplicateResourceException("ProductVariant", "sku", normalizedSku);
        }

        ProductVariant variant = productMapper.toVariantEntity(request, product);
        ProductVariant saved = productVariantRepository.save(variant);
        ensureInventoryRecord(saved);
        return productMapper.toVariantResponse(saved);
    }

    @Override
    @Transactional
    public ProductVariantResponse updateVariant(Long productId, Long variantId, ProductVariantUpdateRequest request) {
        ensureProductExists(productId);
        ProductVariant variant = loadProductVariant(productId, variantId);

        if (request.getSku() != null) {
            String normalizedSku = request.getSku().trim();
            if (normalizedSku.isEmpty()) {
                throw new BadRequestException("Variant SKU must not be blank");
            }
            if (productVariantRepository.existsBySkuIgnoreCaseAndIdNot(normalizedSku, variantId)) {
                throw new DuplicateResourceException("ProductVariant", "sku", normalizedSku);
            }
        }

        productMapper.updateVariantEntity(variant, request);
        return productMapper.toVariantResponse(productVariantRepository.save(variant));
    }

    @Override
    @Transactional
    public void deleteVariant(Long productId, Long variantId) {
        ensureProductExists(productId);
        ProductVariant variant = loadProductVariant(productId, variantId);
        ensureVariantDeletable(variant);
        cartItemRepository.deleteByVariantId(variantId);
        inventoryRepository.deleteByVariantId(variantId);
        cartItemRepository.flush();
        inventoryRepository.flush();
        productVariantRepository.delete(variant);
    }

    private void ensureVariantDeletable(ProductVariant variant) {
        Long variantId = variant.getId();
        if (orderItemRepository.existsByVariantId(variantId)
                || purchaseItemRepository.existsByVariantId(variantId)
                || stockAdjustmentRepository.existsByVariantId(variantId)) {
            throw new BadRequestException(
                    "Cannot delete product variant " + variant.getSku()
                            + " because it is referenced by orders, purchases, or stock adjustments; set status to INACTIVE instead");
        }
    }

    private void attachInitialImages(Product product, List<ProductImageCreateRequest> imageRequests) {
        if (imageRequests == null || imageRequests.isEmpty()) {
            return;
        }
        long primaryCount = imageRequests.stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .count();
        if (primaryCount > 1) {
            throw new BadRequestException("Only one product image can be marked as primary");
        }
        for (ProductImageCreateRequest imageRequest : imageRequests) {
            product.addImage(productMapper.toImageEntity(imageRequest, product));
        }
    }

    private void attachInitialVariants(Product product, List<ProductVariantCreateRequest> variantRequests) {
        if (variantRequests == null || variantRequests.isEmpty()) {
            return;
        }
        Set<String> seenSkus = new HashSet<>();
        for (ProductVariantCreateRequest variantRequest : variantRequests) {
            String normalizedSku = variantRequest.getSku().trim();
            String lowerSku = normalizedSku.toLowerCase(Locale.ROOT);
            if (!seenSkus.add(lowerSku) || productVariantRepository.existsBySkuIgnoreCase(normalizedSku)) {
                throw new DuplicateResourceException("ProductVariant", "sku", normalizedSku);
            }
            product.addVariant(productMapper.toVariantEntity(variantRequest, product));
        }
    }

    private void clearPrimaryImages(Long productId, Long excludedImageId) {
        List<ProductImage> existingImages = productImageRepository.findByProductIdOrderByIsPrimaryDescIdAsc(productId);
        for (ProductImage existing : existingImages) {
            if (Boolean.TRUE.equals(existing.getIsPrimary()) && !existing.getId().equals(excludedImageId)) {
                existing.setIsPrimary(false);
            }
        }
    }

    private Product loadProduct(Long id) {
        return productRepository.findWithRelationsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
    }

    private void ensureProductExists(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "id", productId);
        }
    }

    private Category loadCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", categoryId));
    }

    private Brand loadBrand(Long brandId) {
        return brandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Brand", "id", brandId));
    }

    private ProductImage loadProductImage(Long productId, Long imageId) {
        return productImageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductImage", "id", imageId));
    }

    private ProductVariant loadProductVariant(Long productId, Long variantId) {
        return productVariantRepository.findByIdAndProductId(variantId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductVariant", "id", variantId));
    }

    private void ensureInventoryRecord(ProductVariant variant) {
        if (inventoryRepository.findByVariantId(variant.getId()).isEmpty()) {
            Inventory inventory = new Inventory();
            inventory.setVariant(variant);
            inventoryRepository.save(inventory);
        }
    }
}
