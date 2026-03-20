package com.ecomeda.catalog.observability;

import com.ecomeda.catalog.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Component;

@Component("catalogHealth")
@RequiredArgsConstructor
public class CatalogHealthIndicator implements HealthIndicator {

    private final CategoryRepository categoryRepository;
    private final RedisConnectionFactory redisConnectionFactory;

    @Override
    public Health health() {
        try {
            long categoryCount = categoryRepository.count();

            String redisPing = redisConnectionFactory
                    .getConnection()
                    .ping();

            if (!"PONG".equals(redisPing)) {
                return Health.down()
                        .withDetail("redis", "não respondeu ao PING")
                        .build();
            }

            return Health.up()
                    .withDetail("categories", categoryCount)
                    .withDetail("redis", "UP")
                    .build();

        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}