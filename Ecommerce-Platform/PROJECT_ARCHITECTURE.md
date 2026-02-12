# E-Commerce Microservices Platform - Architecture Documentation

Complete technical documentation covering system architecture, service specifications, event flows, and deployment procedures.

## Project Overview

Enterprise-grade e-commerce platform built with microservices architecture, featuring event-driven communication, distributed tracing, and comprehensive failure handling.

### Key Features

**Microservices Architecture:**
- 10 independent services with clear boundaries
- Event-driven communication via Kafka
- Service discovery with Eureka

**Business Capabilities:**
- Saga pattern for distributed transactions
- Inventory reserve-deduct pattern
- Idempotency with UUID keys
- Order cancellation with rollback

**Resilience & Reliability:**
- Circuit breakers and retry logic
- Bulkheads and rate limiting
- Graceful failure handling
- Compensating transactions

**Observability:**
- Distributed tracing with Zipkin
- Metrics with Prometheus
- Dashboards with Grafana
- Comprehensive logging

### Technology Stack
- **Backend:** Spring Boot 3.x, Java 17
- **Messaging:** Apache Kafka
- **Databases:** MySQL (Orders, Inventory), MongoDB (Products)
- **Service Discovery:** Netflix Eureka
- **API Gateway:** Spring Cloud Gateway
- **Tracing:** Zipkin
- **Metrics:** Prometheus + Grafana
- **Security:** OAuth2 with Keycloak
- **Containerization:** Docker, Docker Compose

---

## System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         API Gateway (8081)                       │
│                    OAuth2 Security + Routing                     │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│                      Eureka Server (8761)                        │
│                      Service Discovery                           │
└─────────────────────────────────────────────────────────────────┘
                              ↓
        ┌─────────────────────┴─────────────────────┐
        ↓                                           ↓
┌──────────────────┐                    ┌──────────────────┐
│  Product Service │                    │  Order Service   │
│    Port: 8082    │                    │   Port: 8083     │
│   MongoDB        │                    │   MySQL          │
└──────────────────┘                    └──────────────────┘
                                                 ↓
                              ┌──────────────────┴──────────────────┐
                              ↓                                     ↓
                    ┌──────────────────┐              ┌──────────────────┐
                    │ Inventory Service│              │ Payment Service  │
                    │   Port: 8084     │              │   Port: 8086     │
                    │   MySQL          │              │   Stateless      │
                    └──────────────────┘              └──────────────────┘
                                                               ↓
                              ┌────────────────────────────────┴────────┐
                              ↓                                         ↓
                    ┌──────────────────┐                    ┌──────────────────┐
                    │ Warehouse Service│                    │ Shipping Service │
                    │   Port: 8087     │                    │   Port: 8088     │
                    │   Stateless      │                    │   Stateless      │
                    └──────────────────┘                    └──────────────────┘
                              ↓                                         ↓
                    ┌──────────────────┐                    ┌──────────────────┐
                    │ Delivery Service │                    │Notification Svc  │
                    │   Port: 8089     │                    │   Port: 8085     │
                    │   Stateless      │                    │   Stateless      │
                    └──────────────────┘                    └──────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│                    Apache Kafka (9092)                           │
│              Event Streaming & Message Broker                    │
└─────────────────────────────────────────────────────────────────┘
                              ↓
        ┌─────────────────────┴─────────────────────┐
        ↓                     ↓                      ↓
┌──────────────┐    ┌──────────────┐      ┌──────────────┐
│   Zipkin     │    │  Prometheus  │      │   Grafana    │
│   (9411)     │    │   (9090)     │      │   (3000)     │
│   Tracing    │    │   Metrics    │      │  Dashboards  │
└──────────────┘    └──────────────┘      └──────────────┘
```

---

## Service Specifications

### 1. Eureka Server (Port 8761)
**Purpose:** Service discovery and registration  
**Technology:** Netflix Eureka  
**Features:**
- Dynamic service registration
- Health monitoring
- Load balancing support
- Dashboard UI

**Access:** http://localhost:8761 (eureka/eureka123)

---

### 2. API Gateway (Port 8081)
**Purpose:** Single entry point, routing, security  
**Technology:** Spring Cloud Gateway  
**Features:**
- OAuth2 authentication with Keycloak
- Request routing to microservices
- Rate limiting
- CORS configuration

---

### 3. Product Service (Port 8082)
**Purpose:** Product catalog management  
**Database:** MongoDB  
**Endpoints:**
- `POST /api/products` - Create product
- `GET /api/products` - Get all products
- `GET /api/products/{id}` - Get product by ID

**Features:**
- Product CRUD operations
- MongoDB for flexible schema
- RESTful API

---

### 4. Order Service (Port 8083)
**Purpose:** Order orchestration and saga coordination  
**Database:** MySQL (orderdb)  
**Endpoints:**
- `POST /api/orders` - Create order
- `GET /api/orders` - Get all orders
- `GET /api/orders/{id}` - Get order by ID
- `DELETE /api/orders/{id}/cancel` - Cancel order

**Features:**
- Idempotency using UUID keys
- Circuit breaker and retry patterns
- Saga orchestration
- Event publishing to Kafka
- Failure compensation

**Kafka Producers:**
- `order-events` → Inventory (reserve stock)
- `order-payment-events` → Payment (trigger payment)
- `order-status-events` → Warehouse, Shipping, Delivery, Notification
- `inventory-reservation-events` → Inventory (deduct/release)

**Kafka Consumers:**
- `payment-events` → Update order status
- `warehouse-events` → Update order status
- `shipping-events` → Update order status
- `delivery-events` → Update order status

---

### 5. Inventory Service (Port 8084)
**Purpose:** Stock management with reserve-deduct pattern  
**Database:** MySQL (inventorydb)  
**Endpoints:**
- `POST /api/inventory` - Create inventory
- `GET /api/inventory` - Get all inventory
- `GET /api/inventory/{productId}` - Get inventory by product ID
- `GET /api/inventory/check?productId={id}&quantity={qty}` - Check availability

**Features:**
- Reserve stock on order placement
- Deduct stock on delivery
- Release stock on cancellation/failure
- Available quantity = Total - Reserved
- Bulkhead and rate limiter patterns

**Kafka Consumers:**
- `order-events` → Reserve stock
- `inventory-reservation-events` → Deduct/Release stock

---

### 6. Payment Service (Port 8086)
**Purpose:** Payment processing simulation  
**Database:** None (stateless)  
**Features:**
- 2-minute processing delay
- 95% success rate simulation
- Secure random for payment gateway
- Transaction ID generation

**Kafka Consumers:**
- `order-payment-events` → Process payment

**Kafka Producers:**
- `payment-events` → Send payment result (COMPLETED/FAILED)

---

### 7. Warehouse Service (Port 8087)
**Purpose:** Item picking and warehouse operations  
**Database:** None (stateless)  
**Features:**
- 3-minute processing delay
- 95% success rate simulation
- Listens to order confirmation

**Kafka Consumers:**
- `order-status-events` (CONFIRMED) → Start warehouse processing

**Kafka Producers:**
- `warehouse-events` → Send warehouse result (COMPLETED/FAILED)

---

### 8. Shipping Service (Port 8088)
**Purpose:** Courier management and shipping  
**Database:** None (stateless)  
**Features:**
- 2-minute processing delay
- 100% success rate
- Listens to processing status

**Kafka Consumers:**
- `order-status-events` (PROCESSING) → Start shipping

**Kafka Producers:**
- `shipping-events` → Send shipping result (COMPLETED)

---

### 9. Delivery Service (Port 8089)
**Purpose:** Final delivery to customer  
**Database:** None (stateless)  
**Features:**
- 5-minute processing delay
- 100% success rate
- Listens to shipped status

**Kafka Consumers:**
- `order-status-events` (SHIPPED) → Start delivery

**Kafka Producers:**
- `delivery-events` → Send delivery result (DELIVERED)

---

### 10. Notification Service (Port 8085)
**Purpose:** Event logging and notifications  
**Database:** None (stateless)  
**Features:**
- Logs all order events
- Logs all status transitions
- Can be extended for email/SMS

**Kafka Consumers:**
- `order-events` → Log order placement
- `order-status-events` → Log status changes

---

## Event Flow

### Happy Path Timeline

```
┌─────────────────────────────────────────────────────────────────┐
│ T+0:00 - Order Placement                                         │
└─────────────────────────────────────────────────────────────────┘
POST /api/orders
    ↓
OrderService.createOrder()
    ├─→ Idempotency check (UUID)
    ├─→ Calculate total (BigDecimal)
    ├─→ Set status: PENDING, paymentStatus: PENDING
    ├─→ Save to database
    ├─→ Send: order-events → InventoryService
    │   └─→ Reserve stock (qty: 50, reserved: 3)
    └─→ Send: order-payment-events → PaymentService

┌─────────────────────────────────────────────────────────────────┐
│ T+2:00 - Payment Processing (2 min delay)                        │
└─────────────────────────────────────────────────────────────────┘
PaymentService.processPayment()
    ├─→ Simulate payment gateway (95% success)
    └─→ Send: payment-events (COMPLETED) → OrderService
            ↓
        OrderEventListener.handlePaymentEvent()
            ├─→ Update status: CONFIRMED
            ├─→ Set confirmedAt timestamp
            ├─→ Set paymentTransactionId
            └─→ Send: order-status-events (CONFIRMED) → WarehouseService

┌─────────────────────────────────────────────────────────────────┐
│ T+5:00 - Warehouse Processing (3 min delay)                      │
└─────────────────────────────────────────────────────────────────┘
WarehouseService.processWarehouse()
    ├─→ Simulate item picking (95% success)
    └─→ Send: warehouse-events (COMPLETED) → OrderService
            ↓
        OrderEventListener.handleWarehouseEvent()
            ├─→ Update status: PROCESSING
            ├─→ Set processingAt timestamp
            └─→ Send: order-status-events (PROCESSING) → ShippingService

┌─────────────────────────────────────────────────────────────────┐
│ T+7:00 - Shipping (2 min delay)                                  │
└─────────────────────────────────────────────────────────────────┘
ShippingService.processShipping()
    ├─→ Simulate courier pickup (100% success)
    └─→ Send: shipping-events (COMPLETED) → OrderService
            ↓
        OrderEventListener.handleShippingEvent()
            ├─→ Update status: SHIPPED
            ├─→ Set shippedAt timestamp
            └─→ Send: order-status-events (SHIPPED) → DeliveryService

┌─────────────────────────────────────────────────────────────────┐
│ T+12:00 - Delivery (5 min delay)                                 │
└─────────────────────────────────────────────────────────────────┘
DeliveryService.processDelivery()
    ├─→ Simulate delivery (100% success)
    └─→ Send: delivery-events (DELIVERED) → OrderService
            ↓
        OrderEventListener.handleDeliveryEvent()
            ├─→ Update status: DELIVERED
            ├─→ Set deliveredAt timestamp
            └─→ Send: inventory-reservation-events (DEDUCT) → InventoryService
                    ↓
                InventoryConsumer.handleInventoryReservation()
                    └─→ Deduct reserved stock (qty: 47, reserved: 0)

RESULT: Order DELIVERED, Inventory deducted from 50 to 47 units
```

### Failure Scenarios

#### Payment Failure (5% chance)
```
T+0:00  - Order created (PENDING), Inventory reserved (3 units)
T+2:00  - Payment fails
        - OrderEventListener.handlePaymentEvent()
          ├─→ Set status: CANCELLED
          ├─→ Set paymentStatus: FAILED
          ├─→ Set failureReason
          └─→ Send: inventory-reservation-events (RELEASE)
        - Inventory released (back to 50 units)

RESULT: Order CANCELLED, Inventory restored
```

#### Warehouse Failure (5% chance)
```
T+0:00  - Order created (PENDING)
T+2:00  - Payment completed (CONFIRMED)
T+5:00  - Warehouse fails
        - OrderEventListener.handleWarehouseEvent()
          ├─→ Set status: CANCELLED
          ├─→ Set failureReason: "Item unavailable"
          └─→ Send: inventory-reservation-events (RELEASE)
        - Inventory released

RESULT: Order CANCELLED, Inventory restored
```

#### Manual Cancellation
```
PENDING/CONFIRMED Status:
- OrderService.cancelOrder()
  ├─→ Set status: CANCELLED
  ├─→ Set cancelledAt timestamp
  └─→ Send: inventory-reservation-events (RELEASE)
- Inventory released

PROCESSING Status:
- OrderService.cancelOrder()
  ├─→ Set requiresManualIntervention: true
  ├─→ Set failureReason: "Cancellation requested during processing"
  └─→ Throw exception: "Manual intervention required"

SHIPPED/DELIVERED Status:
- OrderService.cancelOrder()
  └─→ Throw exception: "Cannot cancel shipped/delivered order"
```

---

## Kafka Topics & Messages

| Topic | Producer | Consumer | Message Type | Purpose |
|-------|----------|----------|--------------|---------|
| **order-events** | Order Service | Inventory Service, Notification Service | OrderPlacedEvent | Reserve stock when order placed |
| **order-payment-events** | Order Service | Payment Service | OrderPlacedEvent | Trigger payment processing |
| **payment-events** | Payment Service | Order Service | Map<String, Object> | Payment result (COMPLETED/FAILED) |
| **warehouse-events** | Warehouse Service | Order Service | Map<String, Object> | Warehouse result (COMPLETED/FAILED) |
| **shipping-events** | Shipping Service | Order Service | Map<String, Object> | Shipping result (COMPLETED) |
| **delivery-events** | Delivery Service | Order Service | Map<String, Object> | Delivery result (DELIVERED) |
| **order-status-events** | Order Service | Warehouse, Shipping, Delivery, Notification | OrderStatusEvent | Order status transitions |
| **inventory-reservation-events** | Order Service | Inventory Service | Map<String, Object> | Stock deduction/release (DEDUCT/RELEASE) |

### Event Structures

**OrderPlacedEvent:**
```java
{
    "orderId": 1,
    "productId": "65f1a2b3c4d5e6f7g8h9i0j1",
    "quantity": 3
}
```

**OrderStatusEvent:**
```java
{
    "orderId": 1,
    "oldStatus": "PENDING",
    "newStatus": "CONFIRMED",
    "message": "Payment completed"
}
```

**payment-events:**
```java
{
    "orderId": 1,
    "status": "COMPLETED",
    "transactionId": "txn_abc123xyz",
    "message": "Payment successful"
}
```

**inventory-reservation-events:**
```java
{
    "orderId": 1,
    "productId": "65f1a2b3c4d5e6f7g8h9i0j1",
    "quantity": 3,
    "action": "DEDUCT" // or "RELEASE"
}
```

---

## Database Schemas

### MySQL - Orders Database

**Table: orders**
```sql
CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(255) UNIQUE,
    status VARCHAR(50) NOT NULL,
    payment_status VARCHAR(50) NOT NULL,
    total_amount DECIMAL(19,2) NOT NULL,
    payment_transaction_id VARCHAR(255),
    retry_count INTEGER DEFAULT 0,
    requires_manual_intervention BOOLEAN DEFAULT FALSE,
    failure_reason TEXT,
    created_at TIMESTAMP,
    confirmed_at TIMESTAMP,
    processing_at TIMESTAMP,
    shipped_at TIMESTAMP,
    delivered_at TIMESTAMP,
    cancelled_at TIMESTAMP,
    INDEX idx_idempotency_key (idempotency_key),
    INDEX idx_status (status)
);
```

**Table: order_line_items**
```sql
CREATE TABLE order_line_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT,
    product_id VARCHAR(255) NOT NULL,
    quantity INTEGER NOT NULL,
    price DECIMAL(19,2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id),
    INDEX idx_order_id (order_id)
);
```

### MySQL - Inventory Database

**Table: inventory**
```sql
CREATE TABLE inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id VARCHAR(255) UNIQUE NOT NULL,
    quantity INTEGER NOT NULL,
    reserved_quantity INTEGER DEFAULT 0,
    INDEX idx_product_id (product_id)
);
```

**Available Quantity Calculation:**
```
Available = quantity - reserved_quantity
```

### MongoDB - Products Database

**Collection: products**
```json
{
    "_id": "65f1a2b3c4d5e6f7g8h9i0j1",
    "name": "iPhone 15 Pro Max",
    "description": "Latest Apple flagship with A17 Pro chip",
    "price": 1299.99
}
```

---

## Deployment Guide

### Prerequisites
- Java 17+
- Maven 3.8+
- Docker & Docker Compose
- 8GB RAM minimum
- Ports 8081-8089, 8761, 9092, 3306, 27017, 9411, 9090, 3000 available

### Step 1: Start Infrastructure

```bash
cd d:\VS_Code_dev\Ecommerce-Platform
docker-compose up -d
```

**Services Started:**
- Kafka (9092)
- Zookeeper (2181)
- MySQL (3306)
- MongoDB (27017)
- Keycloak (8080)
- Zipkin (9411)
- Prometheus (9090)
- Grafana (3000)

**Wait 30 seconds** for services to be ready.

### Step 2: Build All Services

```bash
mvn clean install
```

### Step 3: Start Services (in order)

**Terminal 1 - Eureka Server:**
```bash
cd eureka-server
mvn spring-boot:run
```
Wait 30 seconds, verify at http://localhost:8761

**Terminal 2 - Product Service:**
```bash
cd product-service
mvn spring-boot:run
```

**Terminal 3 - Inventory Service:**
```bash
cd inventory-service
mvn spring-boot:run
```

**Terminal 4 - Order Service:**
```bash
cd order-service
mvn spring-boot:run
```

**Terminal 5 - Payment Service:**
```bash
cd payment-service
mvn spring-boot:run
```

**Terminal 6 - Warehouse Service:**
```bash
cd warehouse-service
mvn spring-boot:run
```

**Terminal 7 - Shipping Service:**
```bash
cd shipping-service
mvn spring-boot:run
```

**Terminal 8 - Delivery Service:**
```bash
cd delivery-service
mvn spring-boot:run
```

**Terminal 9 - Notification Service:**
```bash
cd notification-service
mvn spring-boot:run
```

**Terminal 10 - API Gateway:**
```bash
cd api-gateway
mvn spring-boot:run
```

### Step 4: Verify Deployment

**Check Eureka Dashboard:**
```
http://localhost:8761
Username: eureka
Password: eureka123
```
All 9 services should show as UP.

**Check Service Health:**
```bash
curl http://localhost:8083/actuator/health
curl http://localhost:8084/actuator/health
```

**Check Kafka Topics:**
```bash
docker exec -it kafka kafka-topics --list --bootstrap-server localhost:9092
```

---

## Configuration

### Environment Variables

**Database Configuration:**
```properties
# MySQL
DB_HOST=localhost
DB_PORT=3306
DB_USERNAME=root
DB_PASSWORD=mysql

# MongoDB
MONGO_HOST=localhost
MONGO_PORT=27017
```

**Kafka Configuration:**
```properties
KAFKA_BOOTSTRAP_SERVERS=localhost:9092
```

**Eureka Configuration:**
```properties
EUREKA_URL=http://eureka:eureka123@localhost:8761/eureka
```

### Resilience Configuration

**Circuit Breaker (Order Service):**
```properties
resilience4j.circuitbreaker.instances.orderService.sliding-window-size=10
resilience4j.circuitbreaker.instances.orderService.failure-rate-threshold=50
```

**Retry (Order Service):**
```properties
resilience4j.retry.instances.orderService.max-attempts=3
```

**Bulkhead (Inventory Service):**
```properties
resilience4j.bulkhead.instances.inventoryService.max-concurrent-calls=10
```

**Rate Limiter (Inventory Service):**
```properties
resilience4j.ratelimiter.instances.inventoryService.limit-for-period=10
resilience4j.ratelimiter.instances.inventoryService.limit-refresh-period=1s
```

---

## Monitoring & Observability

### Zipkin Distributed Tracing
**URL:** http://localhost:9411

**Features:**
- Complete request flow across all services
- Kafka message propagation tracking
- Performance bottleneck identification
- Error trace analysis

### Prometheus Metrics
**URL:** http://localhost:9090

**Sample Queries:**
```promql
# Request count
http_server_requests_seconds_count{service="order-service"}

# JVM memory
jvm_memory_used_bytes{service="order-service"}

# Kafka consumer lag
kafka_consumer_lag{topic="order-events"}
```

### Grafana Dashboards
**URL:** http://localhost:3000  
**Credentials:** admin/admin

**Setup:**
1. Add Prometheus datasource: http://prometheus:9090
2. Import dashboard ID: 11378 (Spring Boot 2.1 Statistics)
3. View real-time metrics

---

## Design Patterns

### 1. Saga Pattern
- Order Service orchestrates distributed transaction
- Compensating transactions on failure
- Event-driven coordination

### 2. Event Sourcing
- All state changes via Kafka events
- Complete audit trail
- Event replay capability

### 3. CQRS (Command Query Responsibility Segregation)
- Separate read/write models
- Optimized for scalability

### 4. Reserve-Deduct Pattern
- Reserve inventory on order
- Deduct on successful delivery
- Release on cancellation/failure

### 5. Idempotency
- UUID-based duplicate prevention
- Safe retry mechanism
- Consistent state

---

## Security

### OAuth2 with Keycloak
- API Gateway enforces authentication
- JWT token-based authorization
- Role-based access control (RBAC)

### Database Security
- Encrypted connections
- Parameterized queries (SQL injection prevention)
- Least privilege access

---

## Scalability

### Horizontal Scaling
- Stateless services (Payment, Warehouse, Shipping, Delivery)
- Kafka consumer groups for load distribution
- Database connection pooling

### Performance Optimization
- Async processing with CompletableFuture
- Kafka for non-blocking communication
- Database indexing on frequently queried fields

---

## Production Readiness

### Code Quality
- ✅ BigDecimal for monetary calculations
- ✅ Proper exception handling
- ✅ Comprehensive logging
- ✅ SecureRandom for cryptographic operations
- ✅ Transaction management

### Operational Excellence
- ✅ Health checks on all services
- ✅ Distributed tracing
- ✅ Metrics collection
- ✅ Centralized logging (can be extended with ELK)
- ✅ Circuit breakers and retries

---

## Troubleshooting

### Common Issues

**Services not registering with Eureka:**
- Wait 30-60 seconds after startup
- Check Eureka URL in application.properties
- Verify network connectivity

**Kafka connection errors:**
- Ensure Docker Compose is running
- Check Kafka logs: `docker logs kafka`
- Restart Kafka: `docker-compose restart kafka`

**Order stuck in PENDING:**
- Check payment-service logs
- Verify Kafka topics exist
- Check PaymentConsumer is running

**Database connection errors:**
- Verify MySQL is running: `docker ps`
- Check credentials in application.properties
- Test connection: `docker exec -it mysql mysql -uroot -pmysql`

---

## Additional Resources

- **Postman Testing Guide:** See POSTMAN_TESTING_GUIDE.md
- **Docker Compose:** docker-compose.yml
- **Prometheus Config:** prometheus.yml

---

**Status:** Production Ready  
**Documentation:** Complete  
**Maintained By:** Development Team
