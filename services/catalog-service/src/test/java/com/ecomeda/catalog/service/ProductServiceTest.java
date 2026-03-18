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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductEventPublisher eventPublisher;

    @InjectMocks
    private ProductService productService;

    private Category category;
    private Product product;
    private UUID productId;
    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
        productId = UUID.randomUUID();

        category = Category.builder()
                .id(categoryId)
                .name("Eletrônicos")
                .slug("eletronicos")
                .build();

        product = Product.builder()
                .id(productId)
                .sku("NOTEBOOK-DELL-A1B2")
                .name("Notebook Dell")
                .description("Notebook Dell XPS 15")
                .price(new BigDecimal("4999.99"))
                .imageUrl("https://example.com/notebook.jpg")
                .category(category)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        @DisplayName("deve retornar produto quando encontrado")
        void shouldReturnProduct_whenFound() {
            when(productRepository.findByIdWithCategory(productId))
                    .thenReturn(Optional.of(product));

            ProductResponse response = productService.findById(productId);

            assertThat(response.id()).isEqualTo(productId);
            assertThat(response.name()).isEqualTo("Notebook Dell");
            assertThat(response.categoryName()).isEqualTo("Eletrônicos");
            assertThat(response.price()).isEqualByComparingTo("4999.99");

            verify(productRepository).findByIdWithCategory(productId);
        }

        @Test
        @DisplayName("deve lançar ResourceNotFoundException quando produto não encontrado")
        void shouldThrowNotFoundException_whenNotFound() {
            when(productRepository.findByIdWithCategory(productId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.findById(productId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(productId.toString());
        }
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("deve criar produto com SKU gerado automaticamente")
        void shouldCreateProduct_withGeneratedSku() {
            CreateProductRequest request = new CreateProductRequest(
                    "Notebook Dell XPS",
                    "Descrição do produto",
                    new BigDecimal("4999.99"),
                    "https://example.com/img.jpg",
                    categoryId
            );

            when(categoryRepository.findById(categoryId))
                    .thenReturn(Optional.of(category));
            when(productRepository.existsBySku(anyString()))
                    .thenReturn(false);
            when(productRepository.save(any(Product.class)))
                    .thenAnswer(invocation -> {
                        Product p = invocation.getArgument(0);
                        p.setId(UUID.randomUUID());
                        p.setCreatedAt(LocalDateTime.now());
                        p.setUpdatedAt(LocalDateTime.now());
                        return p;
                    });

            ProductResponse response = productService.create(request);

            assertThat(response.name()).isEqualTo("Notebook Dell XPS");
            assertThat(response.sku()).isNotNull().isNotBlank();
            assertThat(response.sku()).startsWith("NOTEBOOK");
            assertThat(response.price()).isEqualByComparingTo("4999.99");
            assertThat(response.active()).isTrue();

            verify(productRepository).save(any(Product.class));
        }

        @Test
        @DisplayName("deve lançar ResourceNotFoundException quando categoria não encontrada")
        void shouldThrowNotFoundException_whenCategoryNotFound() {
            CreateProductRequest request = new CreateProductRequest(
                    "Produto Teste", "Desc", new BigDecimal("99.99"),
                    null, categoryId
            );

            when(categoryRepository.findById(categoryId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.create(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(categoryId.toString());

            verify(productRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("deve atualizar apenas campos não-null (semântica PATCH)")
        void shouldUpdateOnlyNonNullFields() {
            // Atualiza apenas o preço, mantém nome e descrição originais
            UpdateProductRequest request = new UpdateProductRequest(
                    null,                       // name: não muda
                    null,                       // description: não muda
                    new BigDecimal("3999.99"),  // price: atualiza
                    null,                       // imageUrl: não muda
                    null                        // categoryId: não muda
            );

            when(productRepository.findById(productId))
                    .thenReturn(Optional.of(product));
            when(productRepository.save(any(Product.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            ProductResponse response = productService.update(productId, request);

            assertThat(response.name()).isEqualTo("Notebook Dell");
            assertThat(response.price()).isEqualByComparingTo("3999.99");
            assertThat(response.description()).isEqualTo("Notebook Dell XPS 15");
        }

        @Test
        @DisplayName("deve publicar evento ProductUpdated quando preco muda")
        void shouldPublishEvent_whenPriceChanges() {
            UpdateProductRequest request = new UpdateProductRequest(
                    null, null, new BigDecimal("3999.99"), null, null
            );

            when(productRepository.findById(productId))
                    .thenReturn(Optional.of(product));
            when(productRepository.save(any(Product.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            productService.update(productId, request);

            // Verifica que o publisher foi chamado uma vez
            verify(eventPublisher).publishProductUpdated(any());
        }

        @Test
        @DisplayName("nao deve publicar evento quando apenas imagem muda")
        void shouldNotPublishEvent_whenOnlyImageChanges() {
            UpdateProductRequest request = new UpdateProductRequest(
                    null, null, null, "https://nova-imagem.jpg", null
            );

            when(productRepository.findById(productId))
                    .thenReturn(Optional.of(product));
            when(productRepository.save(any(Product.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            productService.update(productId, request);

            // Mudança de imagem não gera evento Kafka
            verify(eventPublisher, never()).publishProductUpdated(any());
        }

        @Test
        @DisplayName("deve lançar ResourceNotFoundException ao atualizar produto inexistente")
        void shouldThrowNotFoundException_whenProductNotFound() {
            UpdateProductRequest request = new UpdateProductRequest(
                    "Novo Nome", null, null, null, null
            );

            when(productRepository.findById(productId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.update(productId, request))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(productRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("deactivate")
    class Deactivate {

        @Test
        @DisplayName("deve desativar produto (soft delete)")
        void shouldDeactivateProduct() {
            when(productRepository.findById(productId))
                    .thenReturn(Optional.of(product));
            when(productRepository.save(any(Product.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            productService.deactivate(productId);

            assertThat(product.getActive()).isFalse();
            verify(productRepository).save(product);
        }

        @Test
        @DisplayName("deve lançar ResourceNotFoundException ao desativar produto inexistente")
        void shouldThrowNotFoundException_whenProductNotFound() {
            when(productRepository.findById(productId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.deactivate(productId))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(productRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("findAll")
    class FindAll {

        @Test
        @DisplayName("deve retornar página de produtos ativos")
        void shouldReturnPageOfActiveProducts() {
            PageRequest pageable = PageRequest.of(0, 20);
            Page<Product> productPage = new PageImpl<>(List.of(product), pageable, 1);

            when(productRepository.findByActiveTrue(pageable))
                    .thenReturn(productPage);

            Page<ProductResponse> result = productService.findAll(pageable);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).name()).isEqualTo("Notebook Dell");
            assertThat(result.getTotalElements()).isEqualTo(1);
        }
    }
}