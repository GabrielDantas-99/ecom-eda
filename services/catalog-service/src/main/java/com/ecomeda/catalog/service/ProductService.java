package com.ecomeda.catalog.service;

import com.ecomeda.catalog.dto.request.CreateProductRequest;
import com.ecomeda.catalog.dto.request.UpdateProductRequest;
import com.ecomeda.catalog.dto.response.ProductResponse;
import com.ecomeda.catalog.entity.Category;
import com.ecomeda.catalog.entity.Product;
import com.ecomeda.catalog.exception.ResourceNotFoundException;
import com.ecomeda.catalog.kafka.ProductEventPublisher;
import com.ecomeda.catalog.repository.CategoryRepository;
import com.ecomeda.catalog.repository.ProductRepository;
import com.ecomeda.events.catalog.ProductUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    @Cacheable(value = "products-list", key = "#pageable.pageNumber + '-' + #pageable.pageSize")
    public Page<ProductResponse> findAll(Pageable pageable) {
        log.debug("Cache miss: buscando produtos no banco. page={}", pageable.getPageNumber());
        return productRepository.findByActiveTrue(pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "products-list", key = "'category-' + #categoryId + '-' + #pageable.pageNumber")
    public Page<ProductResponse> findByCategory(UUID categoryId, Pageable pageable) {
        if (!categoryRepository.existsById(categoryId)) {
            throw ResourceNotFoundException.category(categoryId);
        }
        return productRepository.findByActiveTrueAndCategoryId(categoryId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String term, Pageable pageable) {
        return productRepository.searchByName(term, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "product", key = "#id")
    public ProductResponse findById(UUID id) {
        log.debug("Cache miss: buscando produto {} no banco", id);
        return productRepository.findByIdWithCategory(id)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.product(id));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "product", key = "'sku-' + #sku")
    public ProductResponse findBySku(String sku) {
        return productRepository.findBySku(sku)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.product(sku));
    }

    @Transactional
    @CacheEvict(value = "products-list", allEntries = true)
    public ProductResponse create(CreateProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> ResourceNotFoundException.category(request.categoryId()));

        String sku = generateSku(request.name());

        if (productRepository.existsBySku(sku)) {
            sku = sku + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        }

        Product product = Product.builder()
                .sku(sku)
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .imageUrl(request.imageUrl())
                .category(category)
                .active(true)
                .build();

        Product saved = productRepository.save(product);
        log.info("Product created: id={}, sku={}", saved.getId(), saved.getSku());

        return toResponse(saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "product", key = "#id"),
            @CacheEvict(value = "products-list", allEntries = true)
    })
    public ProductResponse update(UUID id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.product(id));

        // Captura valores anteriores ANTES de modificar o produto
        // para incluir no evento como oldPrice
        BigDecimal oldPrice = product.getPrice();
        String oldDescription = product.getDescription();

        boolean priceChanged = request.price() != null
                && request.price().compareTo(oldPrice) != 0;
        boolean descriptionChanged = request.description() != null
                && !request.description().equals(oldDescription);

        if (request.name() != null) {
            product.setName(request.name());
        }
        if (request.description() != null) {
            product.setDescription(request.description());
        }
        if (request.price() != null) {
            product.setPrice(request.price());
        }
        if (request.imageUrl() != null) {
            product.setImageUrl(request.imageUrl());
        }
        if (request.categoryId() != null) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> ResourceNotFoundException.category(request.categoryId()));
            product.setCategory(category);
        }

        Product saved = productRepository.save(product);
        log.info("Product updated: id={}, priceChanged={}, descriptionChanged={}",
                id, priceChanged, descriptionChanged);

        if (priceChanged || descriptionChanged) {
            ProductUpdatedEvent.UpdateType updateType = determineUpdateType(priceChanged, descriptionChanged);

            ProductUpdatedEvent event = new ProductUpdatedEvent(
                    saved.getId(),
                    saved.getSku(),
                    saved.getName(),
                    oldPrice,
                    saved.getPrice(),
                    updateType,
                    LocalDateTime.now()
            );

            eventPublisher.publishProductUpdated(event);
        }

        return toResponse(saved);
    }

    private ProductUpdatedEvent.UpdateType determineUpdateType(
            boolean priceChanged, boolean descriptionChanged) {
        if (priceChanged && descriptionChanged) {
            return ProductUpdatedEvent.UpdateType.FULL;
        } else if (priceChanged) {
            return ProductUpdatedEvent.UpdateType.PRICE;
        } else {
            return ProductUpdatedEvent.UpdateType.DESCRIPTION;
        }
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "product", key = "#id"),
            @CacheEvict(value = "products-list", allEntries = true)
    })
    public void deactivate(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.product(id));

        product.setActive(false);
        productRepository.save(product);
        log.info("Product deactivated: id={}, sku={}", id, product.getSku());
    }

    private String generateSku(String productName) {
        String normalized = productName.toUpperCase()
                .replaceAll("[^A-Z0-9\\s]", "")
                .trim();

        String[] words = normalized.split("\\s+");
        StringBuilder sku = new StringBuilder();

        int maxWords = Math.min(words.length, 3);
        for (int i = 0; i < maxWords; i++) {
            if (i > 0) sku.append("-");
            sku.append(words[i].length() > 8 ? words[i].substring(0, 8) : words[i]);
        }

        sku.append("-").append(UUID.randomUUID().toString().substring(0, 4).toUpperCase());

        return sku.toString();
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getImageUrl(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}