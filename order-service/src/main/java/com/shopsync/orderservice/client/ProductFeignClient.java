package com.shopsync.orderservice.client;

import com.shopsync.orderservice.dto.ProductDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "product-service", path = "/products")
public interface ProductFeignClient {

    @GetMapping("/{id}")
    ProductDTO getProductById(@PathVariable("id") Long id);

    @PutMapping("/{id}/deduct-stock")
    ProductDTO deductStock(
            @PathVariable("id") Long id,
            @RequestParam("quantity") Integer quantity);
}
