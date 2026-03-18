package com.ecomeda.catalog.service;

import com.ecomeda.catalog.dto.request.CreateCategoryRequest;
import com.ecomeda.catalog.dto.response.CategoryResponse;
import com.ecomeda.catalog.entity.Category;
import com.ecomeda.catalog.exception.BusinessConflictException;
import com.ecomeda.catalog.exception.ResourceNotFoundException;
import com.ecomeda.catalog.repository.CategoryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    @DisplayName("deve criar categoria com sucesso")
    void shouldCreateCategory_successfully() {
        CreateCategoryRequest request = new CreateCategoryRequest(
                "Eletrônicos", "eletronicos"
        );

        when(categoryRepository.existsBySlug("eletronicos")).thenReturn(false);
        when(categoryRepository.existsByName("Eletrônicos")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            c.setCreatedAt(LocalDateTime.now());
            return c;
        });

        CategoryResponse response = categoryService.create(request);

        assertThat(response.name()).isEqualTo("Eletrônicos");
        assertThat(response.slug()).isEqualTo("eletronicos");
        assertThat(response.id()).isNotNull();
    }

    @Test
    @DisplayName("deve lançar BusinessConflictException para slug duplicado")
    void shouldThrowConflict_whenSlugAlreadyExists() {
        CreateCategoryRequest request = new CreateCategoryRequest(
                "Eletrônicos", "eletronicos"
        );

        when(categoryRepository.existsBySlug("eletronicos")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(BusinessConflictException.class)
                .hasMessageContaining("eletronicos");

        verify(categoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("deve lançar BusinessConflictException para nome duplicado")
    void shouldThrowConflict_whenNameAlreadyExists() {
        CreateCategoryRequest request = new CreateCategoryRequest(
                "Eletrônicos", "eletronicos-2"
        );

        when(categoryRepository.existsBySlug("eletronicos-2")).thenReturn(false);
        when(categoryRepository.existsByName("Eletrônicos")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(BusinessConflictException.class)
                .hasMessageContaining("Eletrônicos");
    }

    @Test
    @DisplayName("deve retornar todas as categorias")
    void shouldReturnAllCategories() {
        List<Category> categories = List.of(
                Category.builder().id(UUID.randomUUID()).name("Eletrônicos")
                        .slug("eletronicos").createdAt(LocalDateTime.now()).build(),
                Category.builder().id(UUID.randomUUID()).name("Informática")
                        .slug("informatica").createdAt(LocalDateTime.now()).build()
        );

        when(categoryRepository.findAll()).thenReturn(categories);

        List<CategoryResponse> result = categoryService.findAll();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(CategoryResponse::slug)
                .containsExactly("eletronicos", "informatica");
    }

    @Test
    @DisplayName("deve lançar ResourceNotFoundException para ID inexistente")
    void shouldThrowNotFoundException_whenCategoryNotFound() {
        UUID id = UUID.randomUUID();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }
}