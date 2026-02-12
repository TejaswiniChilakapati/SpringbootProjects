# E-Commerce Microservices Platform

A production-ready e-commerce system built with Spring Boot microservices, Kafka event streaming, and full observability stack.

## Features

**Core Services:**
- 10 microservices handling order lifecycle
- Event-driven architecture with Kafka
- Saga pattern for distributed transactions
- Service discovery with Eureka

**Business Logic:**
- Inventory reserve-deduct pattern (reserve on order, deduct on delivery)
- Idempotency support with UUID keys
- Order cancellation with inventory rollback
- Payment failure handling

**Resilience:**
- Circuit breakers and retry logic
- Bulkheads and rate limiting
- Graceful failure handling

**Observability:**
- Distributed tracing with Zipkin
- Metrics with Prometheus
- Dashboards with Grafana

## Architecture

### Services

| Service | Port | Database | Purpose |
|---------|------|----------|---------|
| **Eureka Server** | 8761 | - | Service discovery |
| **API Gateway** | 8081 | - | Entry point, OAuth2 |
| **Product Service** | 8082 | MongoDB | Product catalog |
| **Order Service** | 8083 | PostgreSQL | Order orchestration |
| **Inventory Service** | 8084 | PostgreSQL | Stock management |
| **Notification Service** | 8085 | - | Event notifications |
| **Payment Service** | 8086 | - | Payment processing |
| **Warehouse Service** | 8087 | - | Item picking |
| **Shipping Service** | 8088 | - | Courier management |
| **Delivery Service** | 8089 | - | Final delivery |

### Infrastructure

| Component | Port | Purpose |
|-----------|------|---------|
| **Kafka** | 9092 | Event streaming |
| **Zookeeper** | 2181 | Kafka coordination |
| **MySQL** | 3306 | Relational database |
| **MongoDB** | 27017 | Document database |
| **Keycloak** | 8080 | OAuth2 server |
| **Zipkin** | 9411 | Distributed tracing |
| **Prometheus** | 9090 | Metrics collection |
| **Grafana** | 3000 | Metrics visualization |

## Order Flow

```
1. Order Created (T+0s)
   ├─→ order-events → Inventory (reserves stock)
   └─→ order-payment-events → Payment Service

2. Payment Processing (T+10s)
   └─→ payment-events → Order (CONFIRMED)
       └─→ order-status-events (CONFIRMED) → Warehouse Service

3. Warehouse Processing (T+25s)
   └─→ warehouse-events → Order (PROCESSING)
       └─→ order-status-events (PROCESSING) → Shipping Service

4. Shipping (T+45s)
   └─→ shipping-events → Order (SHIPPED)
       └─→ order-status-events (SHIPPED) → Delivery Service

5. Delivery (T+70s)
   └─→ delivery-events → Order (DELIVERED)
       └─→ inventory-reservation-events → Inventory (deducts stock)

All status changes → order-status-events → Notification Service
```

## Quick Start

### 1. Start Infrastructure

```bash
docker-compose up -d
```

Starts: Kafka, MySQL, MongoDB, Keycloak, Zipkin, Prometheus, Grafana

### 2. Build All Services

```bash
mvn clean install
```

### 3. Start Services (in order)

```bash
# Terminal 1 - Eureka Server
cd eureka-server && mvn spring-boot:run

# Wait 30 seconds, then start others:
cd product-service && mvn spring-boot:run
cd inventory-service && mvn spring-boot:run
cd order-service && mvn spring-boot:run
cd payment-service && mvn spring-boot:run
cd warehouse-service && mvn spring-boot:run
cd shipping-service && mvn spring-boot:run
cd delivery-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
cd api-gateway && mvn spring-boot:run
```

### 4. Verify

- **Eureka:** http://localhost:8761 (eureka/eureka123)
- All 9 services should be UP

## API Examples

### Create Product
```bash
POST http://localhost:8082/api/products
{
  "name": "iPhone 15 Pro",
  "description": "Latest Apple smartphone",
  "price": 999.99
}
```

### Create Inventory
```bash
POST http://localhost:8084/api/inventory
{
  "productId": "65f1a2b3c4d5e6f7g8h9i0j1",
  "quantity": 100
}
```

### Place Order
```bash
POST http://localhost:8083/api/orders
{
  "lineItems": [
    {
      "productId": "65f1a2b3c4d5e6f7g8h9i0j1",
      "quantity": 2,
      "price": 999.99
    }
  ]
}
```

### Track Order
```bash
GET http://localhost:8083/api/orders/1

# Response after 70 seconds:
{
  "id": 1,
  "status": "DELIVERED",
  "paymentStatus": "COMPLETED",
  "totalAmount": 1999.98
}
```

## Kafka Topics

| Topic | Producer | Consumer | Purpose |
|-------|----------|----------|---------|
| `order-events` | Order Service | Inventory, Notification | Stock reservation |
| `order-payment-events` | Order Service | Payment Service | Payment trigger |
| `payment-events` | Payment Service | Order Service | Payment result |
| `warehouse-events` | Warehouse Service | Order Service | Warehouse result |
| `shipping-events` | Shipping Service | Order Service | Shipping result |
| `delivery-events` | Delivery Service | Order Service | Delivery result |
| `order-status-events` | Order Service | Warehouse, Shipping, Delivery, Notification | Status transitions |
| `inventory-reservation-events` | Order Service | Inventory Service | Stock deduction/release |

## Monitoring & Observability

### Zipkin Tracing
- **URL:** http://localhost:9411
- View complete request flow across all services

### Prometheus Metrics
- **URL:** http://localhost:9090
- Query: `http_server_requests_seconds_count{service="order-service"}`

### Grafana Dashboards
- **URL:** http://localhost:3000 (admin/admin)
- Add datasource: http://prometheus:9090
- Import dashboard: 11378 (Spring Boot)

## Resilience Patterns

### Order Service
- Circuit Breaker: 50% failure threshold, 10 request window
- Retry: 3 attempts with exponential backoff

### Inventory Service
- Bulkhead: 10 concurrent calls max
- Rate Limiter: 10 requests/second

## Database Schemas

### MySQL - Orders
```sql
CREATE TABLE orders (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  idempotency_key VARCHAR(255) UNIQUE,
  status VARCHAR(50),
  payment_status VARCHAR(50),
  total_amount DECIMAL(19,2),
  payment_transaction_id VARCHAR(255),
  created_at TIMESTAMP,
  confirmed_at TIMESTAMP,
  processing_at TIMESTAMP,
  shipped_at TIMESTAMP,
  delivered_at TIMESTAMP,
  cancelled_at TIMESTAMP
);
```

### MySQL - Inventory
```sql
CREATE TABLE inventory (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id VARCHAR(255) UNIQUE,
  quantity INTEGER,
  reserved_quantity INTEGER DEFAULT 0
);
```

**Available Stock** = quantity - reserved_quantity

## Key Features

### 1. Idempotency
- Each order has unique `idempotencyKey`
- Duplicate requests return existing order
- Prevents double charging

### 2. Inventory Reserve-Deduct Pattern
- **Reserve:** Stock reserved when order placed
- **Deduct:** Reserved stock deducted on delivery
- **Release:** Reserved stock released on cancellation/failure

### 3. Failure Handling
- **Payment Failure:** Order cancelled, inventory released
- **Warehouse Failure:** Order cancelled, inventory released
- **Manual Cancellation:** Inventory released (if before delivery)

## Troubleshooting

### Services not in Eureka
- Wait 30-60 seconds after startup
- Check Eureka: http://localhost:8761

### Kafka errors
- Ensure docker-compose running: `docker-compose ps`
- Restart Kafka: `docker-compose restart kafka`

### Order stuck in PENDING
- Check payment-service logs
- Verify Kafka topics: `docker exec -it kafka kafka-topics --list --bootstrap-server localhost:9092`

## Documentation

- **[Complete Architecture](PROJECT_ARCHITECTURE.md)** - Detailed system design, event flows, database schemas
- **[Postman Testing Guide](POSTMAN_TESTING_GUIDE.md)** - Step-by-step testing instructions
- **[Docker Compose](docker-compose.yml)** - Infrastructure setup
- **[Prometheus Config](prometheus.yml)** - Metrics configuration

## Technology Stack

**Backend:** Spring Boot 3.2, Spring Cloud, Spring Kafka  
**Databases:** MySQL (orders, inventory), MongoDB (products)  
**Messaging:** Apache Kafka  
**Service Discovery:** Netflix Eureka  
**Tracing:** Zipkin  
**Metrics:** Prometheus, Grafana  
**Security:** OAuth2 with Keycloak  
**Resilience:** Resilience4j (circuit breaker, retry, bulkhead, rate limiter)

---

**Status:** Production Ready  
**Documentation:** Complete  
**Testing:** Verified
