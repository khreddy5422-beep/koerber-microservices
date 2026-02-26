# Körber E-Commerce Microservices

A robust inventory and order management system built with **Spring Boot 3.2**, implementing two microservices that communicate via REST APIs.

## Architecture Overview

```
┌──────────────────┐       REST API        ┌──────────────────────┐
│   Order Service   │ ───────────────────► │   Inventory Service   │
│   (Port 8082)     │ ◄─────────────────── │   (Port 8081)         │
│                   │                       │                       │
│  • Place orders   │                       │  • Manage stock       │
│  • Check stock    │                       │  • FEFO deduction     │
│  • H2 Database    │                       │  • Factory Pattern    │
└──────────────────┘                       └──────────────────────┘
```

### Key Design Decisions

- **CommonResponseDTO**: All endpoints return a unified response wrapper with `success`, `message`, `data`, and `statusCode` fields for consistent API behavior across both services.
- **Custom Exceptions**: `ResourceNotFoundException`, `InsufficientStockException`, and `ServiceUnavailableException` with a `GlobalExceptionHandler` that maps each to the appropriate HTTP status and `CommonResponseDTO` error response.
- **Factory Design Pattern**: The Inventory Service uses an `InventoryHandlerFactory` that auto-discovers all `InventoryHandler` implementations. The default handler uses **FEFO (First Expiry, First Out)** strategy. New strategies can be added by simply implementing `InventoryHandler` and annotating with `@Component`.
- **WebClient**: Order Service uses Spring WebFlux's `WebClient` for non-blocking inter-service communication.
- **Liquibase**: Schema creation and CSV data loading are automated at startup.

## Tech Stack

| Component        | Technology              |
|------------------|-------------------------|
| Language         | Java 17                 |
| Framework        | Spring Boot 3.2.5       |
| Database         | H2 (in-memory)          |
| ORM              | Spring Data JPA         |
| Migration        | Liquibase               |
| Build Tool       | Maven                   |
| API Docs         | Swagger / OpenAPI 3     |
| Testing          | JUnit 5, Mockito        |
| Boilerplate      | Lombok                  |

## Prerequisites

- **Java 17** or higher
- **Maven 3.8+**

## Project Setup & Running

### 1. Clone the repository
```bash
git clone <repository-url>
cd koerber-microservices
```

### 2. Start Inventory Service (first)
```bash
cd inventory-service
mvn clean spring-boot:run
```
The service starts on **http://localhost:8081**

### 3. Start Order Service (in a new terminal)
```bash
cd order-service
mvn clean spring-boot:run
```
The service starts on **http://localhost:8082**

### 4. Access Swagger UI
- Inventory Service: http://localhost:8081/swagger-ui.html
- Order Service: http://localhost:8082/swagger-ui.html

### 5. Access H2 Console
- Inventory Service: http://localhost:8081/h2-console (JDBC URL: `jdbc:h2:mem:inventorydb`)
- Order Service: http://localhost:8082/h2-console (JDBC URL: `jdbc:h2:mem:orderdb`)

## Common Response Format

All API endpoints return a unified `CommonResponseDTO<T>`:

```json
{
  "success": true,
  "message": "Description of the result",
  "data": { },
  "statusCode": 200
}
```

**Error responses** follow the same format with `success: false` and `data: null`:

```json
{
  "success": false,
  "message": "Insufficient stock for product 1001. Available: 68, Requested: 999",
  "statusCode": 400
}
```

### Exception Handling

| Exception                    | HTTP Status | When                                          |
|------------------------------|-------------|-----------------------------------------------|
| `ResourceNotFoundException`  | 404         | Product or inventory not found                |
| `InsufficientStockException` | 400         | Not enough stock to fulfill the order         |
| `ServiceUnavailableException`| 503         | Inventory Service is down (Order Service)     |
| `IllegalArgumentException`   | 400         | Invalid request parameters                    |
| `Exception` (catch-all)      | 500         | Unexpected server errors                      |

## API Documentation

### Inventory Service (Port 8081)

#### GET /inventory/{productId}
Returns inventory batches for a product, sorted by expiry date (ascending).

**Example Request:**
```bash
curl http://localhost:8081/inventory/1005
```

**Example Response (200 OK):**
```json
{
  "success": true,
  "message": "Inventory retrieved successfully.",
  "data": {
    "productId": 1005,
    "productName": "Smartwatch",
    "batches": [
      {
        "batchId": 5,
        "quantity": 39,
        "expiryDate": "2026-03-31"
      },
      {
        "batchId": 7,
        "quantity": 40,
        "expiryDate": "2026-04-24"
      },
      {
        "batchId": 2,
        "quantity": 52,
        "expiryDate": "2026-05-30"
      }
    ]
  },
  "statusCode": 200
}
```

**Example Error Response (404 Not Found):**
```json
{
  "success": false,
  "message": "No inventory found for product: 9999",
  "statusCode": 404
}
```

#### POST /inventory/update
Deducts stock from inventory using FEFO strategy.

**Example Request:**
```bash
curl -X POST http://localhost:8081/inventory/update \
  -H "Content-Type: application/json" \
  -d '{"productId": 1002, "quantity": 5}'
```

**Example Response (200 OK):**
```json
{
  "success": true,
  "message": "Inventory updated successfully.",
  "data": {
    "productId": 1002,
    "productName": "Smartphone",
    "quantityDeducted": 5,
    "reservedFromBatchIds": [9],
    "message": "Inventory updated successfully."
  },
  "statusCode": 200
}
```

**Example Error Response (400 Bad Request):**
```json
{
  "success": false,
  "message": "Insufficient stock for product 1002. Available: 112, Requested: 999",
  "statusCode": 400
}
```

### Order Service (Port 8082)

#### POST /order
Places a new order — checks inventory availability, deducts stock, and persists the order.

**Example Request:**
```bash
curl -X POST http://localhost:8082/order \
  -H "Content-Type: application/json" \
  -d '{"productId": 1002, "quantity": 3}'
```

**Example Response (201 Created):**
```json
{
  "success": true,
  "message": "Order placed successfully.",
  "data": {
    "orderId": 11,
    "productId": 1002,
    "productName": "Smartphone",
    "quantity": 3,
    "status": "PLACED",
    "reservedFromBatchIds": [9],
    "message": "Order placed. Inventory reserved."
  },
  "statusCode": 201
}
```

**Example Error Response (404 Not Found):**
```json
{
  "success": false,
  "message": "Product not found or no inventory available for product: 9999",
  "statusCode": 404
}
```

**Example Error Response (503 Service Unavailable):**
```json
{
  "success": false,
  "message": "Inventory service is unavailable.",
  "statusCode": 503
}
```

## Testing

### Run all tests for Inventory Service
```bash
cd inventory-service
mvn test
```

### Run all tests for Order Service
```bash
cd order-service
mvn test
```

### Run all tests from root
```bash
mvn clean test
```

### Test Coverage Summary
| Service           | Unit Tests                         | Integration Tests                          |
|-------------------|------------------------------------|--------------------------------------------|
| Inventory Service | InventoryServiceTest (6 tests)     | InventoryControllerIntegrationTest (4 tests)|
| Order Service     | OrderServiceTest (4 tests)         | OrderControllerIntegrationTest (3 tests)    |

**Unit tests** use JUnit 5 + Mockito to test service logic in isolation.  
**Integration tests** use `@SpringBootTest` with H2 database, `MockMvc`, and `@Transactional` for test isolation.

## Factory Pattern - Extensibility

The Inventory Service is designed for easy extension. To add a new inventory handling strategy:

1. Create a new class implementing `InventoryHandler`:
```java
@Component
public class PerishableInventoryHandler implements InventoryHandler {
    
    @Override
    public String getType() {
        return "PERISHABLE";
    }
    
    @Override
    public InventoryDto.InventoryResponse getInventory(Long productId) {
        // Custom logic for perishable goods
    }
    
    @Override
    public InventoryDto.UpdateResponse deductStock(Long productId, Integer quantity) {
        // Custom deduction strategy (e.g., discard expired batches)
    }
}
```

2. The `InventoryHandlerFactory` will **auto-discover** it — no factory code changes needed.

3. Use it: `handlerFactory.getHandler("PERISHABLE")`

## Project Structure

```
koerber-microservices/
├── inventory-service/
│   ├── src/main/java/com/koerber/inventory/
│   │   ├── config/             # GlobalExceptionHandler
│   │   ├── controller/         # REST controllers
│   │   ├── dto/                # CommonResponseDTO, InventoryDto
│   │   ├── exception/          # ResourceNotFoundException, InsufficientStockException
│   │   ├── model/              # JPA entities
│   │   ├── repository/         # Spring Data repositories
│   │   └── service/
│   │       └── factory/        # Factory Pattern (InventoryHandler, DefaultInventoryHandler, InventoryHandlerFactory)
│   ├── src/main/resources/
│   │   ├── db/changelog/       # Liquibase migrations
│   │   ├── data/               # CSV seed data
│   │   └── application.yml
│   └── src/test/
├── order-service/
│   ├── src/main/java/com/koerber/order/
│   │   ├── config/             # WebClientConfig, GlobalExceptionHandler
│   │   ├── controller/         # REST controllers
│   │   ├── dto/                # CommonResponseDTO, OrderDto
│   │   ├── exception/          # ResourceNotFoundException, InsufficientStockException, ServiceUnavailableException
│   │   ├── model/              # JPA entities (Order, OrderStatus)
│   │   ├── repository/         # Spring Data repositories
│   │   └── service/            # OrderService, InventoryClientService
│   ├── src/main/resources/
│   │   ├── db/changelog/       # Liquibase migrations
│   │   ├── data/               # CSV seed data
│   │   └── application.yml
│   └── src/test/
├── pom.xml                     # Parent POM (aggregator)
└── README.md
```
