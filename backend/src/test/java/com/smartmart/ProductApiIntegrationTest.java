package com.smartmart;

import com.smartmart.model.Product;
import com.smartmart.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        Product product = Product.builder()
                .name("Integration Test Product")
                .description("Test description")
                .price(new BigDecimal("4.99"))
                .stockQuantity(50)
                .category("Test Category")
                .unit("each")
                .available(true)
                .build();
        productRepository.save(product);
    }

    @Test
    void testGetPublicProducts_Returns200() throws Exception {
        mockMvc.perform(get("/api/public/products")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void testGetCategories_Returns200() throws Exception {
        mockMvc.perform(get("/api/public/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void testHealthEndpoint_Returns200() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void testSearchProducts_Returns200() throws Exception {
        mockMvc.perform(get("/api/public/products/search").param("q", "Integration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void testGetProductById_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/api/public/products/99999"))
                .andExpect(status().isNotFound());
    }
}
