package com.smartmart.config;

import com.smartmart.model.Product;
import com.smartmart.model.User;
import com.smartmart.repository.ProductRepository;
import com.smartmart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner initData() {
        return args -> {
            // Create admin user if not exists
            if (!userRepository.existsByEmail("admin@smartmart.com")) {
                User admin = User.builder()
                        .firstName("Admin")
                        .lastName("User")
                        .email("admin@smartmart.com")
                        .password(passwordEncoder.encode("Admin@123"))
                        .phone("+1-555-0100")
                        .role(User.Role.ADMIN)
                        .enabled(true)
                        .build();
                userRepository.save(admin);
                log.info("Admin user created: admin@smartmart.com / Admin@123");
            }

            // Create demo customer if not exists
            if (!userRepository.existsByEmail("customer@smartmart.com")) {
                User customer = User.builder()
                        .firstName("John")
                        .lastName("Doe")
                        .email("customer@smartmart.com")
                        .password(passwordEncoder.encode("Customer@123"))
                        .phone("+1-555-0200")
                        .role(User.Role.CUSTOMER)
                        .enabled(true)
                        .build();
                userRepository.save(customer);
                log.info("Demo customer created: customer@smartmart.com / Customer@123");
            }

            // Seed products if empty
            if (productRepository.count() == 0) {
                seedProducts();
                log.info("Product catalog seeded with sample data");
            }
        };
    }

    private void seedProducts() {
        // Fruits & Vegetables
        productRepository.save(createProduct("Organic Bananas", "Fresh organic bananas, perfect for snacking", new BigDecimal("1.99"), 150, "Fruits & Vegetables", "bunch", "🍌"));
        productRepository.save(createProduct("Red Apples", "Crisp Washington state red apples", new BigDecimal("3.49"), 200, "Fruits & Vegetables", "bag (2lb)", "🍎"));
        productRepository.save(createProduct("Baby Spinach", "Pre-washed organic baby spinach", new BigDecimal("2.99"), 80, "Fruits & Vegetables", "bag (5oz)", "🥬"));
        productRepository.save(createProduct("Cherry Tomatoes", "Vine-ripened sweet cherry tomatoes", new BigDecimal("2.49"), 100, "Fruits & Vegetables", "pint", "🍅"));
        productRepository.save(createProduct("Avocado", "Ripe Hass avocados, ready to eat", new BigDecimal("1.29"), 120, "Fruits & Vegetables", "each", "🥑"));

        // Dairy & Eggs
        productRepository.save(createProduct("Whole Milk", "Fresh whole milk, Grade A", new BigDecimal("3.99"), 90, "Dairy & Eggs", "gallon", "🥛"));
        productRepository.save(createProduct("Large Eggs", "Free-range large eggs", new BigDecimal("4.49"), 60, "Dairy & Eggs", "dozen", "🥚"));
        productRepository.save(createProduct("Cheddar Cheese", "Sharp cheddar cheese block", new BigDecimal("5.99"), 70, "Dairy & Eggs", "lb", "🧀"));
        productRepository.save(createProduct("Greek Yogurt", "Plain non-fat Greek yogurt", new BigDecimal("1.79"), 110, "Dairy & Eggs", "5.3oz", "🥛"));

        // Bakery
        productRepository.save(createProduct("Sourdough Bread", "Artisan sourdough loaf, freshly baked", new BigDecimal("4.99"), 40, "Bakery", "loaf", "🍞"));
        productRepository.save(createProduct("Whole Wheat Bread", "100% whole wheat sandwich bread", new BigDecimal("3.49"), 55, "Bakery", "loaf", "🍞"));
        productRepository.save(createProduct("Croissants", "Buttery flaky croissants, pack of 4", new BigDecimal("5.49"), 30, "Bakery", "4-pack", "🥐"));

        // Meat & Seafood
        productRepository.save(createProduct("Chicken Breast", "Boneless skinless chicken breasts, fresh", new BigDecimal("7.99"), 50, "Meat & Seafood", "lb", "🍗"));
        productRepository.save(createProduct("Atlantic Salmon", "Fresh Atlantic salmon fillets", new BigDecimal("12.99"), 35, "Meat & Seafood", "lb", "🐟"));
        productRepository.save(createProduct("Ground Beef", "85% lean ground beef, fresh", new BigDecimal("5.99"), 65, "Meat & Seafood", "lb", "🥩"));

        // Pantry
        productRepository.save(createProduct("Pasta Spaghetti", "Italian-style spaghetti pasta", new BigDecimal("1.49"), 200, "Pantry", "lb", "🍝"));
        productRepository.save(createProduct("Olive Oil", "Extra virgin olive oil, first cold press", new BigDecimal("8.99"), 75, "Pantry", "16.9oz", "🫙"));
        productRepository.save(createProduct("Brown Rice", "Long grain brown rice", new BigDecimal("3.99"), 130, "Pantry", "2lb bag", "🍚"));
        productRepository.save(createProduct("Canned Tomatoes", "San Marzano whole peeled tomatoes", new BigDecimal("2.29"), 180, "Pantry", "28oz", "🥫"));

        // Beverages
        productRepository.save(createProduct("Orange Juice", "100% fresh squeezed orange juice", new BigDecimal("4.99"), 85, "Beverages", "52oz", "🍊"));
        productRepository.save(createProduct("Sparkling Water", "Unsweetened sparkling water, variety pack", new BigDecimal("6.99"), 95, "Beverages", "12-pack", "💧"));
        productRepository.save(createProduct("Cold Brew Coffee", "Smooth cold brew coffee concentrate", new BigDecimal("7.49"), 45, "Beverages", "32oz", "☕"));
    }

    private Product createProduct(String name, String description, BigDecimal price,
                                   int stock, String category, String unit, String emoji) {
        return Product.builder()
                .name(name)
                .description(description)
                .price(price)
                .stockQuantity(stock)
                .category(category)
                .unit(unit)
                .imageUrl(emoji)
                .available(true)
                .build();
    }
}
