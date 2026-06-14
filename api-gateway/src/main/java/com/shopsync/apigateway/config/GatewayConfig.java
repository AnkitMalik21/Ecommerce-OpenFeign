package com.shopsync.apigateway.config;

import com.shopsync.apigateway.filter.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // ==== AUTH SERVICE (No JWT Required) =====
                .route("auth-service", r -> r
                        .path("/auth/**")
                        .filters(f -> f
                                .stripPrefix(1)
                        )
                        .uri("lb://AUTH-SERVICE")
                )

                // ===== PRODUCT SERVICE (JWT Required) =====
                .route("product-service", r -> r
                        .path("/api/products/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter)
                        )
                        .uri("lb://PRODUCT-SERVICE")
                )

                // ===== ORDER SERVICE (JWT Required) =====
                .route("order-service", r -> r
                        .path("/api/orders/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter)
                        )
                        .uri("lb://ORDER-SERVICE")
                )
                .build();
    }
}
