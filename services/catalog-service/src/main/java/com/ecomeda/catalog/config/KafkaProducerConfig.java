package com.ecomeda.catalog.config;

import com.ecomeda.events.catalog.ProductUpdatedEvent;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaProducerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, ProductUpdatedEvent> productUpdatedProducerFactory() {
        Map<String, Object> config = new HashMap<>();

        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

        // Chave da mensagem: String (será o productId em formato UUID string)
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

        // Valor da mensagem: serializado como JSON via Jackson
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);

        /*
         * acks=all: o broker só confirma o recebimento após
         * TODOS os replicas in-sync receberem a mensagem.
         * Garante durabilidade máxima: zero perda de mensagens.
         *
         * Trade-off: latência maior que acks=1 (só líder confirma)
         * Para eventos de negócio críticos como atualizações de produto,
         * durabilidade vale mais que latência mínima.
         */
        config.put(ProducerConfig.ACKS_CONFIG, "all");

        /*
         * Retries: tenta reenviar até 3 vezes em caso de falha transiente.
         * Combinado com ENABLE_IDEMPOTENCE, garante exactly-once semantics
         * no producer: mesmo com retry, a mensagem não é duplicada.
         */
        config.put(ProducerConfig.RETRIES_CONFIG, 3);
        config.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);

        /*
         * SPRING_JSON_ADD_TYPE_HEADERS: false
         * Não inclui o header com o tipo Java no header Kafka.
         * Se habilitado, o consumer precisaria ter a mesma classe
         * no mesmo pacote para desserializar.
         * Com false, o consumer desserializa pelo conteúdo JSON puro,
         * tornando o sistema mais desacoplado.
         */
        config.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);

        return new DefaultKafkaProducerFactory<>(config);
    }

    @Bean
    public KafkaTemplate<String, ProductUpdatedEvent> productUpdatedKafkaTemplate() {
        return new KafkaTemplate<>(productUpdatedProducerFactory());
    }
}