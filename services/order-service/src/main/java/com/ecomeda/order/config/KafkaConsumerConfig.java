package com.ecomeda.order.config;

import com.ecomeda.events.inventory.StockFailedEvent;
import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuração do Kafka Consumer com factories dedicadas por tipo de evento.
 *
 * Problema anterior: USE_TYPE_INFO_HEADERS = false sem VALUE_DEFAULT_TYPE
 * definido fazia o JsonDeserializer lançar SerializationException porque
 * não sabia para qual classe converter o JSON recebido.
 *
 * Solução: um KafkaListenerContainerFactory por tipo de evento.
 * Cada factory conhece o tipo alvo via VALUE_DEFAULT_TYPE.
 * O @KafkaListener referencia a factory correta via containerFactory.
 *
 * ErrorHandlingDeserializer como wrapper: captura erros de deserialização
 * e os entrega ao listener de forma controlada, evitando que o consumer
 * entre em loop de erro ao encontrar uma mensagem malformada.
 */
@EnableKafka
@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    /**
     * Configurações base compartilhadas por todos os consumers.
     */
    private Map<String, Object> baseConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        config.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        config.put(JsonDeserializer.TRUSTED_PACKAGES, "com.ecomeda.events.*");
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return config;
    }

    private <T> ConcurrentKafkaListenerContainerFactory<String, T> factory(
            Class<T> targetType) {

        Map<String, Object> config = baseConfig();
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, targetType.getName());

        ConsumerFactory<String, T> consumerFactory =
                new DefaultKafkaConsumerFactory<>(config);

        ConcurrentKafkaListenerContainerFactory<String, T> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setConcurrency(3);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, StockReservedEvent>
    stockReservedFactory() {
        return factory(StockReservedEvent.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, StockFailedEvent>
    stockFailedFactory() {
        return factory(StockFailedEvent.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, PaymentConfirmedEvent>
    paymentConfirmedFactory() {
        return factory(PaymentConfirmedEvent.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, PaymentFailedEvent>
    paymentFailedFactory() {
        return factory(PaymentFailedEvent.class);
    }
}