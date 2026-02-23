package com.smartmart;

import com.smartmart.model.Product;
import com.smartmart.repository.ProductRepository;
import com.smartmart.service.ProductService;
import io.micrometer.core.instrument.Counter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private Counter productViewCounter;

    @InjectMocks
    private ProductService productService;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = Product.builder()
                .id(1L)
                .name("Test Apple")
                .price(new BigDecimal("2.99"))
                .stockQuantity(100)
                .category("Fruits & Vegetables")
                .unit("each")
                .available(true)
                .build();
    }

    @Test
    void testGetAllAvailableProducts() {
        when(productRepository.findByAvailableTrue()).thenReturn(List.of(testProduct));
        List<Product> result = productService.getAllAvailableProducts();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Test Apple");
    }

    @Test
    void testFindByIdTracksMetric() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        Optional<Product> result = productService.findById(1L);
        assertThat(result).isPresent();
        verify(productViewCounter, times(1)).increment();
    }

    @Test
    void testSaveProduct() {
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);
        Product saved = productService.saveProduct(testProduct);
        assertThat(saved.getName()).isEqualTo("Test Apple");
        verify(productRepository).save(testProduct);
    }

    @Test
    void testUpdateStock_SufficientStock() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any())).thenReturn(testProduct);
        productService.updateStock(1L, -10);
        assertThat(testProduct.getStockQuantity()).isEqualTo(90);
    }

    @Test
    void testUpdateStock_InsufficientStock_ThrowsException() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        assertThatThrownBy(() -> productService.updateStock(1L, -200))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void testSoftDelete() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any())).thenReturn(testProduct);
        productService.deleteProduct(1L);
        assertThat(testProduct.isAvailable()).isFalse();
    }

    @Test
    void testUpdateProduct_NotFound_ThrowsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> productService.updateProduct(99L, testProduct))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product not found");
    }
}
