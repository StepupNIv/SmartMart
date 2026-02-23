package com.smartmart.controller;

import com.smartmart.model.Product;
import com.smartmart.security.CustomUserDetailsService.CustomUserPrincipal;
import com.smartmart.service.OrderService;
import com.smartmart.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ShopController {

    private final ProductService productService;
    private final OrderService orderService;

    @GetMapping({"/", "/home"})
    public String home(Model model, @AuthenticationPrincipal CustomUserPrincipal principal) {
        List<Product> featuredProducts = productService.getAllAvailableProducts()
                .stream().limit(8).toList();
        List<String> categories = productService.getAllCategories();

        model.addAttribute("featuredProducts", featuredProducts);
        model.addAttribute("categories", categories);

        if (principal != null) {
            model.addAttribute("user", principal.getUser());
        }
        return "home";
    }

    @GetMapping("/products")
    public String products(@RequestParam(required = false) String category,
                            @RequestParam(required = false) String search,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "12") int size,
                            @RequestParam(defaultValue = "name") String sort,
                            Model model,
                            @AuthenticationPrincipal CustomUserPrincipal principal) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(sort));
        Page<Product> productPage;

        if (search != null && !search.trim().isEmpty()) {
            productPage = productService.searchProducts(search.trim(), pageable);
            model.addAttribute("search", search);
        } else if (category != null && !category.trim().isEmpty()) {
            List<Product> categoryProducts = productService.getByCategory(category);
            model.addAttribute("activeCategory", category);
            model.addAttribute("products", categoryProducts);
            model.addAttribute("categories", productService.getAllCategories());
            if (principal != null) model.addAttribute("user", principal.getUser());
            return "products/list";
        } else {
            productPage = productService.getProductsPaged(pageable);
        }

        model.addAttribute("productPage", productPage);
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());

        if (principal != null) model.addAttribute("user", principal.getUser());
        return "products/list";
    }

    @GetMapping("/products/{id}")
    public String productDetail(@PathVariable Long id, Model model,
                                 @AuthenticationPrincipal CustomUserPrincipal principal) {
        Product product = productService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        model.addAttribute("product", product);
        model.addAttribute("relatedProducts",
                productService.getByCategory(product.getCategory())
                        .stream().filter(p -> !p.getId().equals(id)).limit(4).toList());
        if (principal != null) model.addAttribute("user", principal.getUser());
        return "products/detail";
    }
}
