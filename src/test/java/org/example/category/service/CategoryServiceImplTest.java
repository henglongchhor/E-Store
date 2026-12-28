package org.example.category.service;

import org.example.category.dto.request.CategoryCreateRequest;
import org.example.category.entity.Category;
import org.example.category.mapper.CategoryMapper;
import org.example.category.repository.CategoryRepository;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryServiceImplTest {

    @Test
    void createRejectsDuplicateCategoryName() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        CategoryServiceImpl service = new CategoryServiceImpl(
                categoryRepository, mock(CategoryMapper.class), mock(ProductRepository.class));

        CategoryCreateRequest request = CategoryCreateRequest.builder().name("Phones").build();
        when(categoryRepository.existsByNameIgnoreCase("Phones")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.create(request));
    }

    @Test
    void deleteRejectsCategoryReferencedByProducts() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        CategoryServiceImpl service = new CategoryServiceImpl(
                categoryRepository, mock(CategoryMapper.class), productRepository);

        Category category = new Category();
        category.setId(4L);
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(category));
        when(productRepository.existsByCategoryId(4L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> service.delete(4L));
    }

    @Test
    void deleteRemovesUnreferencedCategory() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        CategoryServiceImpl service = new CategoryServiceImpl(
                categoryRepository, mock(CategoryMapper.class), productRepository);

        Category category = new Category();
        category.setId(4L);
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(category));
        when(productRepository.existsByCategoryId(4L)).thenReturn(false);

        service.delete(4L);

        verify(categoryRepository).delete(category);
    }
}
