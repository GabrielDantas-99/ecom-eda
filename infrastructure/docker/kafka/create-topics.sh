#!/bin/bash

# ------------------------------------------------------------
# create-topics.sh
#
# Cria todos os tópicos Kafka necessários para o sistema.
# ------------------------------------------------------------

KAFKA_BROKER="kafka:29092"

echo "Aguardando Kafka inicializar..."
sleep 15

echo "Criando topicos..."

# Tópico: order-placed
# Produtor: Order Service
# Consumidor: Inventory Service
# Payload: dados completos do pedido para reserva de estoque
kafka-topics --create \
--if-not-exists \
--bootstrap-server $KAFKA_BROKER \
--replication-factor 1 \
--partitions 3 \
--topic order-placed

# Tópico: stock-reserved
# Produtor: Inventory Service
# Consumidor: Payment Service
# Payload: confirmação de reserva, dispara o fluxo de pagamento
kafka-topics --create \
--if-not-exists \
--bootstrap-server $KAFKA_BROKER \
--replication-factor 1 \
--partitions 3 \
--topic stock-reserved

# Tópico: stock-failed
# Produtor: Inventory Service
# Consumidor: Order Service
# Payload: motivo da falha, desencadeia cancelamento do pedido
kafka-topics --create \
--if-not-exists \
--bootstrap-server $KAFKA_BROKER \
--replication-factor 1 \
--partitions 3 \
--topic stock-failed

# Tópico: payment-confirmed
# Produtor: Payment Service
# Consumidor: Order Service, Inventory Service
# Payload: confirmação do pagamento, finaliza o fluxo
kafka-topics --create \
--if-not-exists \
--bootstrap-server $KAFKA_BROKER \
--replication-factor 1 \
--partitions 3 \
--topic payment-confirmed

# Tópico: payment-failed
# Produtor: Payment Service
# Consumidor: Order Service, Inventory Service
# Payload: motivo da falha, desencadeia compensação (devolução de estoque)
kafka-topics --create \
--if-not-exists \
--bootstrap-server $KAFKA_BROKER \
--replication-factor 1 \
--partitions 3 \
--topic payment-failed

# Tópico: product-updated
# Produtor: Catalog Service
# Consumidor: extensível (notificações, search index, etc.)
# Payload: dados do produto atualizado
kafka-topics --create \
--if-not-exists \
--bootstrap-server $KAFKA_BROKER \
--replication-factor 1 \
--partitions 3 \
--topic product-updated

echo ""
echo "Topicos criados com sucesso. Listagem:"
echo "--------------------------------------"
kafka-topics --list --bootstrap-server $KAFKA_BROKER
echo "--------------------------------------"