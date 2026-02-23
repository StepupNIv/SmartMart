package com.smartmart.controller;

import com.smartmart.dto.CartItem;
import com.smartmart.dto.OrderRequest;
import com.smartmart.model.Order;
import com.smartmart.model.Product;
import com.smartmart.model.User;
import com.smartmart.security.CustomUserDetailsService.CustomUserPrincipal;
import com.smartmart.service.OrderService;
import com.smartmart.service.ProductService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;
    private final ProductService productService;

    private static final String CART_SESSION_KEY = "cart";

    @SuppressWarnings("unchecked")
    private List<CartItem> getCart(HttpSession session) {
        List<CartItem> cart = (List<CartItem>) session.getAttribute(CART_SESSION_KEY);
        if (cart == null) {
            cart = new ArrayList<>();
            session.setAttribute(CART_SESSION_KEY, cart);
        }
        return cart;
    }

    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long productId,
                             @RequestParam(defaultValue = "1") int quantity,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productService.findById(productId);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Product not found");
            return "redirect:/products";
        }

        Product product = productOpt.get();
        List<CartItem> cart = getCart(session);

        Optional<CartItem> existingItem = cart.stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(existingItem.get().getQuantity() + quantity);
        } else {
            cart.add(new CartItem(productId, product.getName(), quantity,
                                   product.getPrice().doubleValue()));
        }

        redirectAttributes.addFlashAttribute("success",
                product.getName() + " added to cart!");
        return "redirect:/products/" + productId;
    }

    @PostMapping("/cart/update")
    public String updateCart(@RequestParam Long productId,
                              @RequestParam int quantity,
                              HttpSession session) {
        List<CartItem> cart = getCart(session);
        if (quantity <= 0) {
            cart.removeIf(item -> item.getProductId().equals(productId));
        } else {
            cart.stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .ifPresent(item -> item.setQuantity(quantity));
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String removeFromCart(@RequestParam Long productId, HttpSession session) {
        List<CartItem> cart = getCart(session);
        cart.removeIf(item -> item.getProductId().equals(productId));
        return "redirect:/cart";
    }

    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model,
                            @AuthenticationPrincipal CustomUserPrincipal principal) {
        List<CartItem> cart = getCart(session);
        double total = cart.stream().mapToDouble(CartItem::getSubtotal).sum();
        model.addAttribute("cart", cart);
        model.addAttribute("cartTotal", total);
        model.addAttribute("orderRequest", new OrderRequest());
        if (principal != null) model.addAttribute("user", principal.getUser());
        return "orders/cart";
    }

    @PostMapping("/orders/place")
    public String placeOrder(@Valid @ModelAttribute("orderRequest") OrderRequest request,
                              BindingResult result,
                              HttpSession session,
                              Model model,
                              @AuthenticationPrincipal CustomUserPrincipal principal,
                              RedirectAttributes redirectAttributes) {
        List<CartItem> cart = getCart(session);

        if (cart.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Your cart is empty");
            return "redirect:/cart";
        }

        if (result.hasErrors()) {
            double total = cart.stream().mapToDouble(CartItem::getSubtotal).sum();
            model.addAttribute("cart", cart);
            model.addAttribute("cartTotal", total);
            return "orders/cart";
        }

        User user = principal.getUser();
        try {
            Order order = orderService.placeOrder(user, request, cart);
            session.removeAttribute(CART_SESSION_KEY);
            redirectAttributes.addFlashAttribute("success",
                    "Order #" + order.getId() + " placed successfully!");
            return "redirect:/orders/" + order.getId();
        } catch (Exception e) {
            log.error("Order placement failed for user {}: {}", user.getEmail(), e.getMessage());
            redirectAttributes.addFlashAttribute("error", "Order failed: " + e.getMessage());
            return "redirect:/cart";
        }
    }

    @GetMapping("/orders")
    public String myOrders(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
        User user = principal.getUser();
        List<Order> orders = orderService.getUserOrders(user);
        model.addAttribute("orders", orders);
        model.addAttribute("user", user);
        return "orders/list";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserPrincipal principal,
                               Model model) {
        Order order = orderService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        // Security: ensure customer can only see their own orders
        if (!order.getUser().getId().equals(principal.getUser().getId()) &&
            !principal.getUser().getRole().equals(User.Role.ADMIN)) {
            return "redirect:/orders";
        }

        model.addAttribute("order", order);
        model.addAttribute("user", principal.getUser());
        return "orders/detail";
    }
}
