package com.shopsync.orderservice.service;

import com.shopsync.orderservice.client.ProductFeignClient;
import com.shopsync.orderservice.dto.OrderRequest;
import com.shopsync.orderservice.dto.ProductDTO;
import com.shopsync.orderservice.entity.Order;
import com.shopsync.orderservice.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductFeignClient productFeignClient;

    @Transactional
    public Order createOrder(OrderRequest request, String username) {
        // Step 1: Fetch product details via OpenFeign
        ProductDTO product = productFeignClient.getProductById(request.getProductId());

        if (product == null) {
            throw new RuntimeException("Product not found with ID: " + request.getProductId());
        }

        // Step 2: Validate stock availability
        if (product.getStock() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock for product: " + product.getName() 
                    + ". Available: " + product.getStock() + ", Requested: " + request.getQuantity());
        }

        // Step 3: Deduct stock via OpenFeign
        productFeignClient.deductStock(request.getProductId(), request.getQuantity());

        // Step 4: Calculate cost and save order transaction
        double totalCost = product.getPrice() * request.getQuantity();

        Order order = Order.builder()
                .username(username)
                .productId(request.getProductId())
                .productName(product.getName())
                .quantity(request.getQuantity())
                .totalCost(totalCost)
                .build();

        return orderRepository.save(order);
    }

    public List<Order> getOrdersByUser(String username) {
        return orderRepository.findByUsername(username);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }
}
