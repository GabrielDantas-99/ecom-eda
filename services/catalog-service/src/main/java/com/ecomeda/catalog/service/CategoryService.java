package com.ecomeda.catalog.service;

import com.ecomeda.catalog.dto.request.CreateCategoryRequest;
import com.ecomeda.catalog.dto.response.CategoryResponse;
import com.ecomeda.catalog.entity.Category;
import com.ecomeda.catalog.exception.BusinessConflictException;
import com.ecomeda.catalog.exception.ResourceNotFoundException;
import com.ecomeda.catalog.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private static final String CACHE_KEY = "categories:all";

    private final CategoryRepository categoryRepository;
    private final RedisTemplate<String, List<CategoryResponse>> categoryRedisTemplate;

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        List<CategoryResponse> cached = categoryRedisTemplate.opsForValue().get(CACHE_KEY);
        if (cached != null) {
            log.debug("Categories from cache");
            return cached;
        }

        List<CategoryResponse> categories = categoryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();

        categoryRedisTemplate.opsForValue().set(CACHE_KEY, categories, Duration.ofMinutes(30));
        log.debug("Categories cached: {} items", categories.size());
        return categories;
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
                    "Já existe uma categoria com o slug: " + request.slug());
        }
        if (categoryRepository.existsByName(request.name())) {
            throw new BusinessConflictException(
                    "Já existe uma categoria com o nome: " + request.name());
        }

        Category category = Category.builder()
                .name(request.name())
                .slug(request.slug())
                .build();

        Category saved = categoryRepository.save(category);
        categoryRedisTemplate.delete(CACHE_KEY);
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