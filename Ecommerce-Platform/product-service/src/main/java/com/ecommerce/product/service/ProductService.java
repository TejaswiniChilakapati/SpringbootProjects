package com.ecommerce.product.service;

import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository repository;
    private final RestTemplate restTemplate;

    public Product createProduct(Product product) {
        Product saved = repository.save(product);
        
        if (saved.getStockQuantity() != null && saved.getStockQuantity() > 0) {
            String inventoryUrl = "http://inventory-service/api/inventory";
            restTemplate.postForObject(inventoryUrl, 
                new InventoryRequest(saved.getId(), saved.getStockQuantity()), 
                Object.class);
        }
        
        return saved;
    }
    
    record InventoryRequest(String productId, Integer quantity) {}
}
