package com.ecomeda.catalog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Configuração JPA.
 *
 * @EnableJpaAuditing: habilita o preenchimento automático dos campos
 * anotados com @CreatedDate e @LastModifiedDate nas entidades.
 *
 * Como funciona: ao salvar uma entidade, o AuditingEntityListener
 * (declarado nas entidades com @EntityListeners) intercepta o evento
 * e preenche os campos de auditoria automaticamente com LocalDateTime.now().
 *
 * Sem esta anotação, @CreatedDate e @LastModifiedDate seriam ignorados
 * e os campos ficariam null no banco.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}