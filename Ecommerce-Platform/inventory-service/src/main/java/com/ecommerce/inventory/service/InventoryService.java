package com.ecommerce.inventory.service;

import com.ecommerce.inventory.dto.InventoryRequest;
import com.ecommerce.inventory.dto.InventoryResponse;
import com.ecommerce.inventory.model.Inventory;
import com.ecommerce.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InventoryService {
    private final InventoryRepository repository;

    public Inventory createInventory(InventoryRequest request) {
        Inventory inventory = new Inventory();
        inventory.setProductId(request.getProductId());
        inventory.setQuantity(request.getQuantity());
        return repository.save(inventory);
    }

    public InventoryResponse checkStock(String productId) {
        return repository.findByProductId(productId)
            .map(inv -> new InventoryResponse(productId, inv.getQuantity() > 0))
            .orElse(new InventoryResponse(productId, false));
    }

    public void updateStock(String productId, Integer quantity) {
        repository.findByProductId(productId).ifPresent(inventory -> {
            inventory.setQuantity(inventory.getQuantity() - quantity);
            repository.save(inventory);
        });
    }
}
