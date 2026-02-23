package com.smartmart.service;

import com.smartmart.dto.CartItem;
import com.smartmart.dto.OrderRequest;
import com.smartmart.model.Order;
import com.smartmart.model.OrderItem;
import com.smartmart.model.Product;
import com.smartmart.model.User;
import com.smartmart.repository.OrderRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final Counter orderPlacedCounter;
    private final Timer orderProcessingTimer;

    public Order placeOrder(User user, OrderRequest request, List<CartItem> cartItems) {
        return orderProcessingTimer.record(() -> {
            Order order = Order.builder()
                    .user(user)
                    .deliveryAddress(request.getDeliveryAddress())
                    .paymentMethod(request.getPaymentMethod())
                    .paymentStatus("PENDING")
                    .status(Order.OrderStatus.PENDING)
                    .build();

            BigDecimal total = BigDecimal.ZERO;

            for (CartItem cartItem : cartItems) {
                Product product = productService.findById(cartItem.getProductId())
                        .orElseThrow(() -> new IllegalArgumentException(
                            "Product not found: " + cartItem.getProductId()));

                if (product.getStockQuantity() < cartItem.getQuantity()) {
                    throw new IllegalStateException(
                        "Insufficient stock for: " + product.getName() +
                        ". Available: " + product.getStockQuantity());
                }

                OrderItem item = OrderItem.builder()
                        .product(product)
                        .quantity(cartItem.getQuantity())
                        .unitPrice(product.getPrice())
                        .subtotal(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())))
                        .build();

                order.addOrderItem(item);
                total = total.add(item.getSubtotal());

                // Deduct stock
                productService.updateStock(product.getId(), -cartItem.getQuantity());
            }

            order.setTotalAmount(total);
            Order savedOrder = orderRepository.save(order);
            orderPlacedCounter.increment();
            log.info("Order placed: #{} by user: {} | Total: ${}", 
                     savedOrder.getId(), user.getEmail(), total);
            return savedOrder;
        });
    }

    @Transactional(readOnly = true)
    public List<Order> getUserOrders(User user) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public Page<Order> getUserOrdersPaged(User user, Pageable pageable) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    @Transactional(readOnly = true)
    public Optional<Order> findById(Long id) {
        return orderRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public Order updateOrderStatus(Long orderId, Order.OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        order.setStatus(newStatus);
        log.info("Order #{} status updated to: {}", orderId, newStatus);
        return orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalRevenue() {
        return orderRepository.getTotalRevenue();
    }

    @Transactional(readOnly = true)
    public long getTotalOrderCount() {
        return orderRepository.count();
    }

    @Transactional(readOnly = true)
    public long getPendingOrderCount() {
        return orderRepository.countByStatus(Order.OrderStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public long getRecentOrderCount() {
        return orderRepository.countOrdersSince(LocalDateTime.now().minusHours(24));
    }
}
