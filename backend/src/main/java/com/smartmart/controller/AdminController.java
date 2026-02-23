package com.smartmart.controller;

import com.smartmart.model.Order;
import com.smartmart.model.Product;
import com.smartmart.security.CustomUserDetailsService.CustomUserPrincipal;
import com.smartmart.service.OrderService;
import com.smartmart.service.ProductService;
import com.smartmart.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final ProductService productService;
    private final OrderService orderService;
    private final UserService userService;

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model, @AuthenticationPrincipal CustomUserPrincipal principal) {
        model.addAttribute("totalProducts", productService.getTotalProductCount());
        model.addAttribute("totalOrders", orderService.getTotalOrderCount());
        model.addAttribute("totalUsers", userService.getTotalUserCount());
        model.addAttribute("totalRevenue", orderService.getTotalRevenue());
        model.addAttribute("pendingOrders", orderService.getPendingOrderCount());
        model.addAttribute("recentOrders", orderService.getRecentOrderCount());
        model.addAttribute("lowStockProducts", productService.getLowStockProducts(10));
        model.addAttribute("user", principal.getUser());
        return "admin/dashboard";
    }

    // ----------- PRODUCTS -----------

    @GetMapping("/products")
    public String listProducts(@RequestParam(defaultValue = "0") int page, Model model,
                                @AuthenticationPrincipal CustomUserPrincipal principal) {
        Page<Product> productPage = productService.getProductsPaged(
                PageRequest.of(page, 15, Sort.by("createdAt").descending()));
        model.addAttribute("productPage", productPage);
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("user", principal.getUser());
        return "admin/products";
    }

    @GetMapping("/products/new")
    public String newProductForm(Model model, @AuthenticationPrincipal CustomUserPrincipal principal) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("user", principal.getUser());
        return "admin/product-form";
    }

    @PostMapping("/products/save")
    public String saveProduct(@Valid @ModelAttribute("product") Product product,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes,
                               @AuthenticationPrincipal CustomUserPrincipal principal) {
        if (result.hasErrors()) {
            model.addAttribute("categories", productService.getAllCategories());
            model.addAttribute("user", principal.getUser());
            return "admin/product-form";
        }
        productService.saveProduct(product);
        redirectAttributes.addFlashAttribute("success", "Product saved successfully!");
        return "redirect:/admin/products";
    }

    @GetMapping("/products/edit/{id}")
    public String editProductForm(@PathVariable Long id, Model model,
                                   @AuthenticationPrincipal CustomUserPrincipal principal) {
        Product product = productService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        model.addAttribute("product", product);
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("user", principal.getUser());
        return "admin/product-form";
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        productService.deleteProduct(id);
        redirectAttributes.addFlashAttribute("success", "Product removed from catalog.");
        return "redirect:/admin/products";
    }

    // ----------- ORDERS -----------

    @GetMapping("/orders")
    public String listOrders(@RequestParam(defaultValue = "0") int page, Model model,
                              @AuthenticationPrincipal CustomUserPrincipal principal) {
        Page<Order> orderPage = orderService.getAllOrders(
                PageRequest.of(page, 20, Sort.by("createdAt").descending()));
        model.addAttribute("orderPage", orderPage);
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("orderStatuses", Order.OrderStatus.values());
        model.addAttribute("user", principal.getUser());
        return "admin/orders";
    }

    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(@PathVariable Long id,
                                     @RequestParam Order.OrderStatus status,
                                     RedirectAttributes redirectAttributes) {
        orderService.updateOrderStatus(id, status);
        redirectAttributes.addFlashAttribute("success", "Order #" + id + " status updated to " + status);
        return "redirect:/admin/orders";
    }

    // ----------- USERS -----------

    @GetMapping("/users")
    public String listUsers(Model model, @AuthenticationPrincipal CustomUserPrincipal principal) {
        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("user", principal.getUser());
        return "admin/users";
    }
}
