package com.smartmart.service;

import com.smartmart.model.Product;
import com.smartmart.repository.ProductRepository;
import io.micrometer.core.instrument.Counter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final Counter productViewCounter;

    @Transactional(readOnly = true)
    public List<Product> getAllAvailableProducts() {
        return productRepository.findByAvailableTrue();
    }

    @Transactional(readOnly = true)
    public Page<Product> getProductsPaged(Pageable pageable) {
        return productRepository.findByAvailableTrue(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Product> searchProducts(String keyword, Pageable pageable) {
        return productRepository.searchProducts(keyword, pageable);
    }

    @Transactional(readOnly = true)
    public Optional<Product> findById(Long id) {
        productViewCounter.increment();
        return productRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Product> getByCategory(String category) {
        return productRepository.findByCategoryAndAvailableTrue(category);
    }

    @Transactional(readOnly = true)
    public List<String> getAllCategories() {
        return productRepository.findDistinctCategories();
    }

    public Product saveProduct(Product product) {
        log.info("Saving product: {}", product.getName());
        return productRepository.save(product);
    }

    public Product updateProduct(Long id, Product updatedProduct) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
        product.setName(updatedProduct.getName());
        product.setDescription(updatedProduct.getDescription());
        product.setPrice(updatedProduct.getPrice());
        product.setStockQuantity(updatedProduct.getStockQuantity());
        product.setCategory(updatedProduct.getCategory());
        product.setUnit(updatedProduct.getUnit());
        product.setImageUrl(updatedProduct.getImageUrl());
        product.setAvailable(updatedProduct.isAvailable());
        return productRepository.save(product);
    }

    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
        product.setAvailable(false); // Soft delete
        productRepository.save(product);
        log.info("Product soft-deleted: {}", id);
    }

    @Transactional(readOnly = true)
    public List<Product> getLowStockProducts(int threshold) {
        return productRepository.findByStockQuantityLessThan(threshold);
    }

    @Transactional(readOnly = true)
    public long getTotalProductCount() {
        return productRepository.countByAvailableTrue();
    }

    public void updateStock(Long productId, int quantityChange) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        int newStock = product.getStockQuantity() + quantityChange;
        if (newStock < 0) {
            throw new IllegalStateException("Insufficient stock for product: " + product.getName());
        }
        product.setStockQuantity(newStock);
        productRepository.save(product);
    }
}
