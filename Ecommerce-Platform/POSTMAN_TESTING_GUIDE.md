# Postman Testing Guide - E-Commerce Platform

This guide covers all API endpoints for testing the microservices platform.

## Quick Start

Make sure all services are running:
- Eureka (8761), Product (8082), Order (8083), Inventory (8084), Payment (8086)
- Warehouse (8087), Shipping (8088), Delivery (8089), Notification (8085)
- Docker containers: Kafka, MySQL, MongoDB

Start Docker: `docker-compose up -d`

---

## API Endpoints

### Product Service (Port 8082)

**1. Create Product**
```
POST http://localhost:8082/api/products
Content-Type: application/json

{
  "name": "iPhone 15 Pro",
  "description": "Apple flagship phone",
  "price": 1299.99
}

Response: Product object with generated ID
```

**2. Get All Products**
```
GET http://localhost:8082/api/products

Response: Array of all products
```

**3. Get Product by ID**
```
GET http://localhost:8082/api/products/{productId}

Response: Single product object
```

---

### Inventory Service (Port 8084)

**4. Create Inventory**
```
POST http://localhost:8084/api/inventory
Content-Type: application/json

{
  "productId": "your-product-id",
  "quantity": 50
}

Response: Inventory object with id, quantity, reservedQuantity
```

**5. Get Inventory by Product ID**
```
GET http://localhost:8084/api/inventory/{productId}

Response: Inventory details for the product
```

**6. Check Stock Availability**
```
GET http://localhost:8084/api/inventory/check?productId={id}&quantity={qty}

Response: {"productId": "...", "available": true/false}
```

**7. Get All Inventory**
```
GET http://localhost:8084/api/inventory

Response: Array of all inventory records
```

---

### Order Service (Port 8083)

**8. Create Order**
```
POST http://localhost:8083/api/orders
Content-Type: application/json

{
  "lineItems": [
    {
      "productId": "your-product-id",
      "quantity": 2,
      "price": 1299.99
    }
  ]
}

Response: Order with status PENDING, auto-generated idempotencyKey
Note: Order will automatically progress through workflow
```

**9. Get Order by ID**
```
GET http://localhost:8083/api/orders/{orderId}

Response: Complete order details with current status
```

**10. Get All Orders**
```
GET http://localhost:8083/api/orders

Response: Array of all orders
```

**11. Get Orders (Paginated)**
```
GET http://localhost:8083/api/orders/paged?page=0&size=20

Response: Page object with orders
```

**12. Update Order Status (Manual)**
```
PATCH http://localhost:8083/api/orders/{orderId}/status?status=SHIPPED

Response: Updated order object
Available statuses: PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED
```

**13. Cancel Order**
```
DELETE http://localhost:8083/api/orders/{orderId}/cancel

Response: Success message or error
Note: Can only cancel PENDING/CONFIRMED orders
```

---

## Testing Scenarios

### Scenario 1: Happy Path - Complete Order Flow

Step 1: Create a product
Step 2: Add inventory for that product (quantity: 50)
Step 3: Place an order for 3 units
Step 4: Wait and track order status every 20 seconds
Step 5: After 100 seconds, order should be DELIVERED
Step 6: Check inventory - should be 47 units (50 - 3)

Expected Timeline:
- 0s: Order created (PENDING)
- 10s: Payment processed (CONFIRMED)
- 28s: Warehouse picked items (PROCESSING)
- 48s: Order shipped (SHIPPED)
- 100s: Order delivered (DELIVERED)

### Scenario 2: Idempotency Test

Step 1: Create order with custom idempotencyKey
Step 2: Send same request again with same idempotencyKey
Result: Both requests return the same order ID, no duplicate created

### Scenario 3: Order Cancellation

Step 1: Create an order
Step 2: Immediately cancel it (while PENDING or CONFIRMED)
Result: Order cancelled, inventory released

Step 3: Try to cancel a SHIPPED order
Result: Error - cannot cancel shipped orders

### Scenario 4: Out of Stock

Step 1: Create product with inventory of 5 units
Step 2: Try to order 10 units
Result: Order fails or inventory shows unavailable

### Scenario 5: Payment Failure (5% random chance)

When payment fails:
- Order status changes to CANCELLED
- Payment status shows FAILED
- Inventory reservation is released
- Check inventory to confirm quantity restored

### Scenario 6: Manual Status Update

Step 1: Create an order
Step 2: Use PATCH endpoint to manually change status to SHIPPED
Step 3: Verify shippedAt timestamp is set
Result: Useful for testing without waiting for automatic workflow

---

## Monitoring URLs

- Eureka Dashboard: http://localhost:8761 (eureka/eureka123)
- Zipkin Tracing: http://localhost:9411
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin/admin)

---

## Common Issues

**Order stuck at PENDING**
- Check if payment-service is running
- Verify Kafka is up: `docker ps | findstr kafka`

**Order stuck at CONFIRMED**
- Check if warehouse-service is running
- Look for deserialization errors in logs

**Inventory not deducted**
- Wait full 100 seconds for delivery
- Inventory deducts only after DELIVERED status

**Service not in Eureka**
- Wait 30-60 seconds for registration
- Check service logs for connection errors

---

## Quick Reference

Order Status Flow:
PENDING → CONFIRMED → PROCESSING → SHIPPED → DELIVERED

Payment Status:
PENDING → COMPLETED (or FAILED)

Inventory Flow:
Available → Reserved (on order) → Deducted (on delivery)

Timing:
- Payment: ~10 seconds
- Warehouse: ~15 seconds after payment
- Shipping: ~20 seconds after warehouse
- Delivery: ~25 seconds after shipping
- Total: ~100 seconds end-to-end
