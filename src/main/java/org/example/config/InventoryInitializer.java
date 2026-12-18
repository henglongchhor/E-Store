package org.example.config;

import lombok.RequiredArgsConstructor;
import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.product.repository.ProductVariantRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class InventoryInitializer implements ApplicationRunner {

    private final ProductVariantRepository variantRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        variantRepository.findVariantsWithoutInventory().forEach(variant -> {
            Inventory inventory = new Inventory();
            inventory.setVariant(variant);
            inventoryRepository.save(inventory);
        });
    }
}
