# Supermarket POS Sales API

REST API for managing supermarket sales transactions built with Spring Boot 3.x and Java 17.

## Prerequisites

- **Java 17** or higher
- **Maven 3.9+** (or use the included Maven wrapper)

## Project Structure

```
pos-api/
├── src/
│   ├── main/
│   │   ├── java/com/supermarket/pos/
│   │   │   ├── PosApiApplication.java
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── service/
│   │   │   ├── repository/
│   │   │   ├── entity/
│   │   │   ├── dto/
│   │   │   ├── enums/
│   │   │   ├── exception/
│   │   │   └── client/
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       ├── java/com/supermarket/pos/
│       └── resources/
│           └── application-test.yml
├── pom.xml
└── README.md
```

## Dependencies

- **Spring Boot 3.2.1**
  - spring-boot-starter-web
  - spring-boot-starter-data-jpa
  - spring-boot-starter-validation
  - spring-boot-starter-webflux (for WebClient)
- **H2 Database** (in-memory for development/testing)
- **SpringDoc OpenAPI 2.3.0** (Swagger UI)
- **Lombok** (code generation)
- **JUnit 5** (testing)
- **Mockito** (mocking)
- **WireMock 3.0.1** (HTTP mocking for integration tests)

## Building the Project

### Using Maven Wrapper (recommended)

```bash
# Windows
./mvnw.cmd clean install

# Linux/Mac
./mvnw clean install
```

### Using System Maven

```bash
mvn clean install
```

## Running the Application

```bash
# Using Maven Wrapper
./mvnw.cmd spring-boot:run

# Using System Maven
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

## API Documentation

Once the application is running, access:

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI Spec**: http://localhost:8080/v3/api-docs
- **H2 Console**: http://localhost:8080/h2-console

## Testing

### Run all tests

```bash
./mvnw.cmd test
```

### Run tests with coverage report

```bash
./mvnw.cmd verify
```

Coverage reports are generated in `target/site/jacoco/index.html`

## Code Coverage Requirements

- **Overall project**: 80% line coverage minimum
- **Service layer**: 90% line coverage minimum

The build will fail if these thresholds are not met.

## Configuration

Key configuration properties in `application.yml`:

```yaml
pos:
  product-api:
    base-url: http://localhost:8081
    timeout-seconds: 3
  customer-api:
    base-url: http://localhost:8082
    timeout-seconds: 3
  sale:
    freeze-timeout-minutes: 120
    freeze-check-interval-ms: 60000
```

## External Service Integration

The API integrates with two external services:

1. **Product API** (port 8081): Product information and stock management
2. **Customer API** (port 8082): Customer information and credit validation

For testing, these services are mocked using WireMock.

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/sales` | Create a new sale |
| GET | `/api/v1/sales` | List sales (paginated) |
| GET | `/api/v1/sales/{id}` | Get sale by ID |
| POST | `/api/v1/sales/{id}/items` | Add item to sale |
| PUT | `/api/v1/sales/{id}/items/{itemId}` | Update item quantity |
| DELETE | `/api/v1/sales/{id}/items/{itemId}` | Remove item |
| POST | `/api/v1/sales/{id}/checkout` | Checkout sale |
| POST | `/api/v1/sales/{id}/cancel` | Cancel sale |
| POST | `/api/v1/sales/{id}/freeze` | Freeze sale |
| POST | `/api/v1/sales/{id}/resume` | Resume frozen sale |
| POST | `/api/v1/sales/{id}/return` | Process return |
| GET | `/api/v1/sales/{id}/receipt` | Get receipt |
| GET | `/api/v1/products/barcode/{barcode}` | Get product by barcode |
| GET | `/api/v1/products/search?name={name}` | Search products |
| GET | `/api/v1/customers/document/{doc}` | Get customer by document |
| GET | `/api/v1/customers/search?name={name}` | Search customers |

## License

Copyright © 2024 Supermarket POS API
