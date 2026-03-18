package com.ecomeda.catalog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;

/**
 * Configuração JPA.
 *
 * @EnableJpaAuditing: habilita o preenchimento automático dos campos
 * anotados com @CreatedDate e @LastModifiedDate nas entidades.
 *
 * @EnableJpaRepositories: instrui o Spring Data a escanear o pacote
 * "repository" exclusivamente como repositórios JPA.
 * Sem isso, com spring-data-redis no classpath, o Spring tenta
 * identificar se cada repositório é JPA ou Redis e emite warnings
 * de ambiguidade no boot.
 *
 * @EnableRedisRepositories(basePackages = {}): desabilita a busca
 * por repositórios Redis. Usamos Redis apenas como cache via
 * @Cacheable, não como repositório de dados.
 */
@Configuration
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = "com.ecomeda.catalog.repository")
@EnableRedisRepositories(basePackages = {})
public class JpaConfig {
}