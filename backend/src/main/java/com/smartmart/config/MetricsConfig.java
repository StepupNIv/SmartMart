package com.smartmart.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class MetricsConfig {

    // Track active users for Gauge
    public static final AtomicInteger ACTIVE_SESSIONS = new AtomicInteger(0);

    @Bean
    public Counter orderPlacedCounter(MeterRegistry registry) {
        return Counter.builder("smartmart.orders.placed.total")
                .description("Total number of orders placed")
                .tag("app", "smartmart")
                .register(registry);
    }

    @Bean
    public Counter userRegistrationCounter(MeterRegistry registry) {
        return Counter.builder("smartmart.users.registered.total")
                .description("Total number of user registrations")
                .tag("app", "smartmart")
                .register(registry);
    }

    @Bean
    public Counter productViewCounter(MeterRegistry registry) {
        return Counter.builder("smartmart.products.viewed.total")
                .description("Total number of product page views")
                .tag("app", "smartmart")
                .register(registry);
    }

    @Bean
    public Gauge activeSessionsGauge(MeterRegistry registry) {
        return Gauge.builder("smartmart.sessions.active", ACTIVE_SESSIONS, AtomicInteger::get)
                .description("Number of active user sessions")
                .tag("app", "smartmart")
                .register(registry);
    }

    @Bean
    public Timer orderProcessingTimer(MeterRegistry registry) {
        return Timer.builder("smartmart.orders.processing.duration")
                .description("Time to process an order")
                .tag("app", "smartmart")
                .register(registry);
    }
}
