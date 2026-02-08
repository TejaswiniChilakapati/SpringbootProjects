# E-commerce Microservices Platform

Spring Boot microservices-based e-commerce application with service discovery, API gateway, event-driven architecture, and observability.

## Architecture

- **Product Service** (Port 8082) → MongoDB (productdb)
- **Order Service** (Port 8083) → MySQL (orderdb)
- **Inventory Service** (Port 8084) → PostgreSQL (inventorydb)
- **Notification Service** (Port 8085) → Kafka Consumer
- **API Gateway** (Port 8081) → Routes requests
- **Eureka Server** (Port 8761) → Service discovery (secured: eureka/eureka123)

## Prerequisites

- Java 17+
- Maven 3.6+
- MongoDB (localhost:27017)
- MySQL (localhost:3306)
- PostgreSQL (localhost:5432)
- Docker & Docker Compose

## Setup Instructions

### 1. Start Databases Locally

**MongoDB:**
```bash
mongod --dbpath /path/to/data
```

**MySQL:**
```bash
mysql -u root -p
CREATE DATABASE orderdb;
```

**PostgreSQL:**
```bash
psql -U postgres
CREATE DATABASE inventorydb;
```

### 2. Start Docker Services

```bash
cd Ecommerce-Platform
docker-compose up -d
```

This starts:
- Kafka & Zookeeper
- Keycloak (http://localhost:8080, admin/admin)
- Prometheus (http://localhost:9090)
- Grafana (http://localhost:3000, admin/admin)

### 3. Configure Keycloak

1. Access Keycloak: http://localhost:8080
2. Login: admin/admin
3. Create realm: `ecommerce`
4. Create client: `backend-service`
   - Client Protocol: openid-connect
   - Access Type: confidential
   - Valid Redirect URIs: *
5. Create roles: `user`, `admin`
6. Create test user and assign roles

### 4. Build All Services

```bash
cd eureka-server && mvn clean package
cd ../api-gateway && mvn clean package
cd ../product-service && mvn clean package
cd ../order-service && mvn clean package
cd ../inventory-service && mvn clean package
cd ../notification-service && mvn clean package
```

### 5. Run Services (in order)

**Terminal 1 - Eureka Server:**
```bash
cd eureka-server
mvn spring-boot:run
```
Access: http://localhost:8761 (eureka/eureka123)

**Terminal 2 - API Gateway:**
```bash
cd api-gateway
mvn spring-boot:run
```

**Terminal 3 - Product Service:**
```bash
cd product-service
mvn spring-boot:run
```

**Terminal 4 - Order Service:**
```bash
cd order-service
mvn spring-boot:run
```

**Terminal 5 - Inventory Service:**
```bash
cd inventory-service
mvn spring-boot:run
```

**Terminal 6 - Notification Service:**
```bash
cd notification-service
mvn spring-boot:run
```

## Testing the Application

### 1. Get Keycloak Token

```bash
curl -X POST http://localhost:8080/realms/ecommerce/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=backend-service" \
  -d "client_secret=<YOUR_CLIENT_SECRET>" \
  -d "username=<YOUR_USERNAME>" \
  -d "password=<YOUR_PASSWORD>" \
  -d "grant_type=password"
```

### 2. Create Product

```bash
curl -X POST http://localhost:8081/api/products \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop","description":"Gaming Laptop","price":1500.00}'
```

### 3. Create Inventory

```bash
curl -X POST http://localhost:8081/api/inventory \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"productId":"<PRODUCT_ID>","quantity":100}'
```

### 4. Place Order (Triggers Kafka Event)

```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"productId":"<PRODUCT_ID>","quantity":2}'
```

**Event Flow:**
1. Order Service publishes to `order-events` topic
2. Inventory Service consumes → Updates stock
3. Notification Service consumes → Logs notification

## Observability

### Prometheus
- URL: http://localhost:9090
- Metrics: All services expose `/actuator/prometheus`

### Grafana
- URL: http://localhost:3000
- Login: admin/admin
- Add Prometheus datasource: http://prometheus:9090
- Import Spring Boot dashboard

### Actuator Endpoints
- Health: http://localhost:808X/actuator/health
- Metrics: http://localhost:808X/actuator/metrics
- Circuit Breakers: http://localhost:8083/actuator/health/circuitbreakers

## Resilience4j Features

**Order Service:**
- Circuit Breaker: 50% failure threshold, 10 sliding window
- Retry: 3 max attempts

**Inventory Service:**
- Bulkhead: 10 max concurrent calls
- Rate Limiter: 10 requests/second

## Project Structure

```
Ecommerce-Platform/
├── docker-compose.yml
├── prometheus.yml
├── eureka-server/
├── api-gateway/
├── product-service/
├── order-service/
├── inventory-service/
└── notification-service/
```

## Ports Summary

| Service | Port |
|---------|------|
| Eureka Server | 8761 |
| API Gateway | 8081 |
| Product Service | 8082 |
| Order Service | 8083 |
| Inventory Service | 8084 |
| Notification Service | 8085 |
| Keycloak | 8080 |
| Prometheus | 9090 |
| Grafana | 3000 |
| Kafka | 9092 |

## Troubleshooting

1. **Eureka Dashboard 401**: Use credentials eureka/eureka123
2. **JWT Token Invalid**: Verify Keycloak realm and issuer-uri
3. **Kafka Connection**: Ensure Kafka is running on localhost:9092
4. **Database Connection**: Check database credentials and ports
5. **Circuit Breaker**: Monitor via /actuator/health endpoint
