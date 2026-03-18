package com.ecomeda.catalog.repository;

import com.ecomeda.catalog.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> findByActiveTrueAndCategoryId(UUID categoryId, Pageable pageable);

    /**
     * Alternativa para produção: Elasticsearch para busca full-text.
     */
    @Query("SELECT p FROM Product p WHERE p.active = true " +
            "AND LOWER(p.name) LIKE LOWER(CONCAT('%', :term, '%'))")
    Page<Product> searchByName(@Param("term") String term, Pageable pageable);

    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.id = :id AND p.active = true")
    Optional<Product> findByIdWithCategory(@Param("id") UUID id);
}