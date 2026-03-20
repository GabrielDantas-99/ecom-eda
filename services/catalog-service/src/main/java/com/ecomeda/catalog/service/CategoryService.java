package com.ecomeda.catalog.service;

import com.ecomeda.catalog.dto.request.CreateCategoryRequest;
import com.ecomeda.catalog.dto.response.CategoryResponse;
import com.ecomeda.catalog.entity.Category;
import com.ecomeda.catalog.exception.BusinessConflictException;
import com.ecomeda.catalog.exception.ResourceNotFoundException;
import com.ecomeda.catalog.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    @Cacheable(value = "categories", key = "'all'")
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(UUID id) {
        return categoryRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.category(id));
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        if (categoryRepository.existsBySlug(request.slug())) {
            throw new BusinessConflictException(
                    "Já existe uma categoria com o slug: " + request.slug()
            );
        }

        if (categoryRepository.existsByName(request.name())) {
            throw new BusinessConflictException(
                    "Já existe uma categoria com o nome: " + request.name()
            );
        }

        Category category = Category.builder()
                .name(request.name())
                .slug(request.slug())
                .build();

        Category saved = categoryRepository.save(category);
        log.info("Category created: id={}, slug={}", saved.getId(), saved.getSlug());

        return toResponse(saved);
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getCreatedAt()
        );
    }
}