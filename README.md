# E-Com EDA - Plataforma de E-commerce Event-Driven

Plataforma de e-commerce baseada em microsservicos orientados a eventos,
utilizando Apache Kafka como backbone de comunicacao assincrona.

## Arquitetura

```
Angular SPA -> API Gateway -> Microsservicos -> Kafka -> Microsservicos
```

Cada microsservico possui seu proprio banco PostgreSQL (Database per Service).
A comunicacao entre servicos ocorre exclusivamente via eventos no Kafka,
eliminando chamadas sincronas e garantindo resiliencia por design.

## Stack

| Tecnologia     | Versao | Uso                          |
| -------------- | ------ | ---------------------------- |
| Java           | 21     | Linguagem dos microsservicos |
| Spring Boot    | 3.x    | Framework backend            |
| Apache Kafka   | 7.6.0  | Mensageria assincrona        |
| PostgreSQL     | 16     | Persistencia relacional      |
| Redis          | 7.2    | Cache distribuido            |
| Keycloak       | 24     | Identity Provider OAuth2/JWT |
| Angular        | 18+    | Frontend SPA                 |
| Docker         | -      | Containerizacao              |
| Kubernetes/EKS | -      | Orquestracao em producao     |

## Microsservicos

| Servico           | Porta | Banco PostgreSQL |
| ----------------- | ----- | ---------------- |
| catalog-service   | 8081  | localhost:5432   |
| order-service     | 8082  | localhost:5433   |
| inventory-service | 8083  | localhost:5434   |
| payment-service   | 8084  | localhost:5435   |

## Infraestrutura Local

| Servico  | Porta | Acesso                |
| -------- | ----- | --------------------- |
| Kafka    | 9092  | localhost:9092        |
| Kafka UI | 8090  | http://localhost:8090 |
| Redis    | 6379  | localhost:6379        |
| Keycloak | 8080  | http://localhost:8080 |

## Topicos Kafka

| Topico            | Produtor          | Consumidor(es)                   |
| ----------------- | ----------------- | -------------------------------- |
| order-placed      | Order Service     | Inventory Service                |
| stock-reserved    | Inventory Service | Payment Service                  |
| stock-failed      | Inventory Service | Order Service                    |
| payment-confirmed | Payment Service   | Order Service, Inventory Service |
| payment-failed    | Payment Service   | Order Service, Inventory Service |
| product-updated   | Catalog Service   | (extensivel)                     |

## Fluxo Principal (Happy Path)

```
1. POST /orders -> Order Service
2. Order Service publica OrderPlaced
3. Inventory Service reserva estoque -> publica StockReserved
4. Payment Service processa pagamento -> publica PaymentConfirmed
5. Order Service atualiza status para PAID
```

## Fluxo de Compensacao (Saga Pattern)

```
Falha de estoque:
OrderPlaced -> StockFailed -> Order CANCELED

Falha de pagamento:
StockReserved -> PaymentFailed -> estoque liberado -> Order CANCELED
```

## Como rodar localmente

### Pre-requisitos

- Docker e Docker Compose instalados
- Java 21
- Maven 3.9+
- Node.js 20+ (para o frontend)

### 1. Subir a infraestrutura

```bash
docker-compose up -d
```

### 2. Verificar saude dos containers

```bash
docker-compose ps
```

Todos os containers devem estar com status `healthy`.

### 3. Verificar topicos Kafka

Acesse http://localhost:8090 (Kafka UI) e confirme que os 6 topicos foram criados.

### 4. Subir os microsservicos (cada um em um terminal)

```bash
cd services/catalog-service && mvn spring-boot:run
cd services/order-service && mvn spring-boot:run
cd services/inventory-service && mvn spring-boot:run
cd services/payment-service && mvn spring-boot:run
```

### 5. Subir o frontend

```bash
cd frontend && npm install && ng serve
```

## Estrutura do Repositorio

```
ecom-eda/
├── docker-compose.yml              # Infraestrutura local completa
├── infrastructure/
│   ├── docker/
│   │   ├── kafka/
│   │   │   └── create-topics.sh   # Script de criacao de topicos
│   │   └── nginx/                 # Configuracao do API Gateway
│   └── k8s/                       # Manifests Kubernetes
├── services/
│   ├── catalog-service/           # Gerenciamento de produtos
│   ├── order-service/             # Gerenciamento de pedidos
│   ├── inventory-service/         # Controle de estoque
│   └── payment-service/           # Processamento de pagamentos
├── shared/
│   └── ecom-events/               # Biblioteca de eventos compartilhados
└── frontend/                      # Angular 18 SPA
```

## Seguranca

- OAuth2/JWT via Keycloak
- Endpoints publicos: listagem de produtos
- Endpoints autenticados: criacao de pedidos (ROLE_USER)
- Endpoints administrativos: gestao de produtos e estoque (ROLE_ADMIN)

## Credenciais de Desenvolvimento

> Nunca use estas credenciais em producao.

| Servico            | Usuario        | Senha          |
| ------------------ | -------------- | -------------- |
| Keycloak           | admin          | admin          |
| Postgres Catalog   | catalog_user   | catalog_pass   |
| Postgres Order     | order_user     | order_pass     |
| Postgres Inventory | inventory_user | inventory_pass |
| Postgres Payment   | payment_user   | payment_pass   |
