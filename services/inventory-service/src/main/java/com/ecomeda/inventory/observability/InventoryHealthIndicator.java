package com.ecomeda.inventory.observability;

import com.ecomeda.inventory.repository.InventoryItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("inventoryHealth")
@RequiredArgsConstructor
public class InventoryHealthIndicator implements HealthIndicator {

    private final InventoryItemRepository inventoryItemRepository;

    @Override
    public Health health() {
        try {
            long itemCount = inventoryItemRepository.count();
            return Health.up()
                    .withDetail("inventoryItems", itemCount)
                    .build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}