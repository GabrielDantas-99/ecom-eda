package com.ecomeda.catalog.config;

import com.ecomeda.catalog.dto.response.CategoryResponse;
import com.ecomeda.catalog.dto.response.ProductResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
public class RedisConfig {

    private ObjectMapper baseObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        Jackson2JsonRedisSerializer<ProductResponse> productSerializer =
                new Jackson2JsonRedisSerializer<>(baseObjectMapper(), ProductResponse.class);

        RedisCacheConfiguration productConfig = RedisCacheConfiguration
                .defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(productSerializer))
                .disableCachingNullValues()
                .entryTtl(Duration.ofMinutes(10));

        Map<String, RedisCacheConfiguration> configs = new HashMap<>();
        configs.put("product", productConfig);

        return RedisCacheManager.builder(connectionFactory)
                .withInitialCacheConfigurations(configs)
                .disableCreateOnMissingCache()
                .build();
    }

    @Bean
    public RedisTemplate<String, List<CategoryResponse>> categoryRedisTemplate(
            RedisConnectionFactory connectionFactory) {

        ObjectMapper mapper = baseObjectMapper();

        RedisSerializer<List<CategoryResponse>> listSerializer =
                new RedisSerializer<>() {
                    private final TypeReference<List<CategoryResponse>> typeRef =
                            new TypeReference<>() {};

                    @Override
                    public byte[] serialize(List<CategoryResponse> value)
                            throws SerializationException {
                        if (value == null) return new byte[0];
                        try {
                            return mapper.writeValueAsBytes(value);
                        } catch (Exception e) {
                            throw new SerializationException("Error serializing categories", e);
                        }
                    }

                    @Override
                    public List<CategoryResponse> deserialize(byte[] bytes)
                            throws SerializationException {
                        if (bytes == null || bytes.length == 0) return null;
                        try {
                            return mapper.readValue(bytes, typeRef);
                        } catch (Exception e) {
                            throw new SerializationException("Error deserializing categories", e);
                        }
                    }
                };

        RedisTemplate<String, List<CategoryResponse>> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(listSerializer);
        template.afterPropertiesSet();
        return template;
    } 
}