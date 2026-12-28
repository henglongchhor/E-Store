package org.example.brand.service;

import org.example.brand.dto.request.BrandCreateRequest;
import org.example.brand.dto.response.BrandResponse;
import org.example.brand.entity.Brand;
import org.example.brand.mapper.BrandMapper;
import org.example.brand.repository.BrandRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BrandServiceImplTest {

    @Test
    void createRejectsDuplicateBrandName() {
        BrandRepository brandRepository = mock(BrandRepository.class);
        BrandServiceImpl service = new BrandServiceImpl(
                brandRepository, mock(BrandMapper.class), mock(ProductRepository.class));

        BrandCreateRequest request = BrandCreateRequest.builder().name("Apple").build();
        when(brandRepository.existsByNameIgnoreCase("Apple")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.create(request));
    }

    @Test
    void deleteRejectsBrandReferencedByProducts() {
        BrandRepository brandRepository = mock(BrandRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        BrandServiceImpl service = new BrandServiceImpl(
                brandRepository, mock(BrandMapper.class), productRepository);

        Brand brand = new Brand();
        brand.setId(3L);
        when(brandRepository.findById(3L)).thenReturn(Optional.of(brand));
        when(productRepository.existsByBrandId(3L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> service.delete(3L));
    }

    @Test
    void deleteRemovesUnreferencedBrand() {
        BrandRepository brandRepository = mock(BrandRepository.class);
        BrandMapper mapper = mock(BrandMapper.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        BrandServiceImpl service = new BrandServiceImpl(brandRepository, mapper, productRepository);

        Brand brand = new Brand();
        brand.setId(3L);
        brand.setName("Sony");
        when(brandRepository.findById(3L)).thenReturn(Optional.of(brand));
        when(productRepository.existsByBrandId(3L)).thenReturn(false);
        when(mapper.toResponse(brand)).thenReturn(BrandResponse.builder().id(3L).name("Sony").build());

        assertEquals("Sony", service.getById(3L).getName());
        service.delete(3L);

        verify(brandRepository).delete(brand);
    }
}
