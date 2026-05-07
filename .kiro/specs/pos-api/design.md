# Design Document

## Overview

The Supermarket POS Sales API is a Spring Boot 3.x REST application that manages supermarket sales transactions. It follows a layered architecture (Controller → Service → Repository) with integration to two external services (Product API and Customer API) via HTTP clients. All monetary values use `BigDecimal` with 2 decimal places. The application uses H2 for development/testing and is schema-compatible with PostgreSQL for production.

---

## Architecture

### Layered Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    HTTP Clients                          │
│         (ProductApiClient, CustomerApiClient)            │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Controller Layer                       │
│  ProductController, CustomerController, SaleController  │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                    Service Layer                         │
│   ProductService, CustomerService, SaleService,         │
│   CheckoutService, ReturnService, ReceiptService,        │
│   FreezeExpiryScheduler                                  │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                  Repository Layer                        │
│         SaleRepository, SaleItemRepository,             │
│         ReturnRepository                                 │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Database (H2 / PostgreSQL)             │
└─────────────────────────────────────────────────────────┘
```

### Package Structure

```
com.supermarket.pos
├── config/
│   ├── OpenApiConfig.java
│   ├── WebClientConfig.java
│   └── SchedulerConfig.java
├── controller/
│   ├── ProductController.java
│   ├── CustomerController.java
│   └── SaleController.java
├── service/
│   ├── ProductService.java
│   ├── CustomerService.java
│   ├── SaleService.java
│   ├── CheckoutService.java
│   ├── ReturnService.java
│   ├── ReceiptService.java
│   └── FreezeExpiryScheduler.java
├── repository/
│   ├── SaleRepository.java
│   ├── SaleItemRepository.java
│   └── ReturnRepository.java
├── entity/
│   ├── Sale.java
│   ├── SaleItem.java
│   └── ReturnRecord.java
├── dto/
│   ├── request/
│   │   ├── CreateSaleRequest.java
│   │   ├── AddItemRequest.java
│   │   ├── UpdateItemRequest.java
│   │   ├── CheckoutRequest.java
│   │   └── ReturnRequest.java
│   ├── response/
│   │   ├── SaleResponse.java
│   │   ├── SaleItemResponse.java
│   │   ├── ProductResponse.java
│   │   ├── CustomerResponse.java
│   │   ├── ReceiptResponse.java
│   │   └── PagedResponse.java
│   └── external/
│       ├── ExternalProductDto.java
│       └── ExternalCustomerDto.java
├── enums/
│   ├── SaleStatus.java
│   └── PaymentMethod.java
├── exception/
│   ├── GlobalExceptionHandler.java
│   ├── SaleNotFoundException.java
│   ├── InvalidSaleStateException.java
│   ├── InsufficientStockException.java
│   ├── CreditNotApprovedException.java
│   ├── ExternalServiceException.java
│   └── ErrorResponse.java
└── client/
    ├── ProductApiClient.java
    └── CustomerApiClient.java
```

---

## Database Design

### Entity: Sale

```sql
CREATE TABLE sale (
    id                BIGSERIAL PRIMARY KEY,
    status            VARCHAR(30)    NOT NULL,
    payment_method    VARCHAR(10),

    customer_id       VARCHAR(100),

    terminal_id       VARCHAR(100)   NOT NULL,
    cashier_id        VARCHAR(100)   NOT NULL,

    subtotal          NUMERIC(19,2)  NOT NULL DEFAULT 0.00,
    tax_amount        NUMERIC(19,2)  NOT NULL DEFAULT 0.00,
    discount_amount   NUMERIC(19,2)  NOT NULL DEFAULT 0.00,
    total             NUMERIC(19,2)  NOT NULL DEFAULT 0.00,

    amount_tendered   NUMERIC(19,2),
    change_amount     NUMERIC(19,2),

    created_at        TIMESTAMP      NOT NULL,
    updated_at        TIMESTAMP      NOT NULL,
    frozen_at         TIMESTAMP,
    completed_at      TIMESTAMP
);
```

### Entity: SaleItem

```sql
CREATE TABLE sale_item (
    id          BIGSERIAL PRIMARY KEY,
    sale_id     BIGINT         NOT NULL REFERENCES sale(id),
    barcode     VARCHAR(100)   NOT NULL,
    product_name VARCHAR(255)  NOT NULL,
    unit_price  NUMERIC(19,2)  NOT NULL,
    quantity    INTEGER        NOT NULL CHECK (quantity > 0),
    line_total  NUMERIC(19,2)  NOT NULL
);
```

### Entity: ReturnRecord

```sql
CREATE TABLE return_record (
    id              BIGSERIAL PRIMARY KEY,
    sale_id         BIGINT         NOT NULL REFERENCES sale(id),
    sale_item_id    BIGINT         NOT NULL REFERENCES sale_item(id),
    return_quantity INTEGER        NOT NULL CHECK (return_quantity > 0),
    refund_amount   NUMERIC(19,2)  NOT NULL,
    returned_at     TIMESTAMP      NOT NULL
);
```

### JPA Entity Relationships

- `Sale` has a `@OneToMany` relationship to `SaleItem` (cascade ALL, orphanRemoval = true).
- `Sale` has a `@OneToMany` relationship to `ReturnRecord` (cascade ALL).
- `SaleItem` has a `@ManyToOne` relationship to `Sale`.
- `ReturnRecord` has a `@ManyToOne` to `Sale` and `@ManyToOne` to `SaleItem`.

---

## Sale State Machine

```
                    ┌─────────┐
                    │  ACTIVE │◄──────────────────┐
                    └────┬────┘                   │
                         │                        │
          ┌──────────────┼──────────────┐         │
          │              │              │         │
          ▼              ▼              ▼         │
    ┌──────────┐   ┌──────────┐   ┌──────────┐   │
    │COMPLETED │   │CANCELLED │   │  FROZEN  │───┘
    └────┬─────┘   └──────────┘   └────┬─────┘
         │                             │
         │                        (timeout)
         │                             │
         ▼                             ▼
  ┌──────────────────┐          ┌──────────┐
  │PARTIALLY_RETURNED│◄────┐    │CANCELLED │
  └────────┬─────────┘     │    └──────────┘
           │               │
           │ (partial)     │
           ▼               │
      ┌──────────┐         │
      │ RETURNED │─────────┘
      └──────────┘
```

Transition enforcement is implemented in `SaleService` using a `Map<SaleStatus, Set<SaleStatus>>` of allowed transitions. Any attempt to transition outside this map throws `InvalidSaleStateException` (HTTP 409).

---

## External Service Integration

### ProductApiClient

- Uses Spring `WebClient` (non-blocking) or `RestClient` (Spring Boot 3.2+).
- Base URL configured via `pos.product-api.base-url` property.
- Timeout configured via `pos.product-api.timeout-seconds` property (default: 3).
- Methods:
  - `getProductByBarcode(String barcode): ExternalProductDto`
  - `searchProductsByName(String name): List<ExternalProductDto>`
  - `getStockByBarcode(String barcode): Integer`

### CustomerApiClient

- Uses Spring `RestClient`.
- Base URL configured via `pos.customer-api.base-url` property.
- Timeout configured via `pos.customer-api.timeout-seconds` property (default: 3).
- Methods:
  - `getCustomerByDocument(String documentNumber): ExternalCustomerDto`
  - `searchCustomersByName(String name): List<ExternalCustomerDto>`

### Error Handling for External Clients

- HTTP 404 from external API → throw `ResourceNotFoundException` (mapped to HTTP 404).
- HTTP 5xx or connection timeout from external API → throw `ExternalServiceException` (mapped to HTTP 503).
- Both clients wrap all HTTP errors using `onStatus` handlers.

---

## API Endpoint Design

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/v1/products/barcode/{barcode}` | Get product by barcode |
| GET | `/api/v1/products/search?name={name}` | Search products by name |
| GET | `/api/v1/customers/document/{documentNumber}` | Get customer by document |
| GET | `/api/v1/customers/search?name={name}` | Search customers by name |
| POST | `/api/v1/sales` | Create a new sale |
| GET | `/api/v1/sales` | List sales (paginated, filterable) |
| GET | `/api/v1/sales/{saleId}` | Get sale by ID |
| POST | `/api/v1/sales/{saleId}/items` | Add item to sale |
| PUT | `/api/v1/sales/{saleId}/items/{itemId}` | Update item quantity |
| DELETE | `/api/v1/sales/{saleId}/items/{itemId}` | Remove item from sale |
| POST | `/api/v1/sales/{saleId}/checkout` | Checkout sale |
| POST | `/api/v1/sales/{saleId}/cancel` | Cancel sale |
| POST | `/api/v1/sales/{saleId}/freeze` | Freeze sale |
| POST | `/api/v1/sales/{saleId}/resume` | Resume frozen sale |
| POST | `/api/v1/sales/{saleId}/return` | Process return |
| GET | `/api/v1/sales/{saleId}/receipt` | Get receipt |

---

## DTO Design

### CreateSaleRequest
```java
public record CreateSaleRequest(
    String customerId  // optional
) {}
```

### AddItemRequest
```java
public record AddItemRequest(
    @NotBlank String barcode,
    @Min(1) Integer quantity
) {}
```

### UpdateItemRequest
```java
public record UpdateItemRequest(
    @Min(1) Integer quantity
) {}
```

### CheckoutRequest
```java
public record CheckoutRequest(
    @NotNull PaymentMethod paymentMethod,
    BigDecimal amountTendered  // required for CASH
) {}
```

### ReturnRequest
```java
public record ReturnRequest(
    @NotEmpty List<ReturnItemRequest> items
) {}

public record ReturnItemRequest(
    @NotNull Long itemId,
    @Min(1) Integer returnQuantity
) {}
```

### ErrorResponse
```java
public record ErrorResponse(
    LocalDateTime timestamp,
    int status,
    String error,
    String message,
    String path
) {}
```

---

## Checkout Flow (Sequence)

```
Cashier → POST /api/v1/sales/{id}/checkout
  → CheckoutService.checkout(saleId, request)
    → SaleService.getSaleOrThrow(saleId)
    → Validate sale status is ACTIVE or FROZEN
    → For each SaleItem:
        → ProductApiClient.getStockByBarcode(barcode)
        → If stock < quantity → throw InsufficientStockException
    → If CREDIT payment:
        → CustomerApiClient.getCustomerByDocument(customerId)
        → If creditStatus != APPROVED → throw CreditNotApprovedException
    → If CASH payment:
        → If amountTendered < subtotal → throw InsufficientPaymentException
        → changeAmount = amountTendered - subtotal
    → sale.setStatus(COMPLETED)
    → sale.setPaymentMethod(paymentMethod)
    → sale.setAmountTendered(amountTendered)
    → sale.setChangeAmount(changeAmount)
    → sale.setCompletedAt(now)
    → SaleRepository.save(sale)
    → return SaleResponse
```

---

## Freeze Expiry Scheduler

`FreezeExpiryScheduler` is a Spring `@Scheduled` component that runs every minute.

```java
@Scheduled(fixedRateString = "${pos.sale.freeze-check-interval-ms:60000}")
public void expireFrozenSales() {
    Duration timeout = Duration.ofMinutes(freezeTimeoutMinutes);
    LocalDateTime cutoff = LocalDateTime.now().minus(timeout);
    List<Sale> expired = saleRepository.findByStatusAndFrozenAtBefore(FROZEN, cutoff);
    expired.forEach(sale -> {
        sale.setStatus(CANCELLED);
        saleRepository.save(sale);
    });
}
```

Configuration property: `pos.sale.freeze-timeout-minutes` (default: 30).

---

## Monetary Calculation Strategy

All monetary calculations use `BigDecimal` with `RoundingMode.HALF_UP` and scale 2:

```java
// Line total
BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity))
    .setScale(2, RoundingMode.HALF_UP);

// Subtotal
BigDecimal subtotal = items.stream()
    .map(SaleItem::getLineTotal)
    .reduce(BigDecimal.ZERO, BigDecimal::add)
    .setScale(2, RoundingMode.HALF_UP);

// Change
BigDecimal change = amountTendered.subtract(subtotal)
    .setScale(2, RoundingMode.HALF_UP);
```

JSON serialization uses `@JsonSerialize(using = MoneySerializer.class)` or Jackson's `@JsonFormat(shape = STRING)` with a custom `BigDecimalSerializer` to enforce 2 decimal places.

---

## Global Exception Handling

`GlobalExceptionHandler` extends `ResponseEntityExceptionHandler` and handles:

| Exception | HTTP Status |
|-----------|-------------|
| `SaleNotFoundException` | 404 |
| `ResourceNotFoundException` (product/customer) | 404 |
| `InvalidSaleStateException` | 409 |
| InsufficientStockException | 409 |
| `CreditNotApprovedException` | 422 |
| `InsufficientPaymentException` | 422 |
| `InvalidReturnQuantityException` | 422 |
| `ExternalServiceException` | 503 |
| `MethodArgumentNotValidException` | 400 |
| `ConstraintViolationException` | 400 |
| `Exception` (fallback) | 500 |

All responses use the `ErrorResponse` record structure.

---

## Testing Strategy

### Unit Tests (JUnit 5 + Mockito)

Target: **90%+ line coverage on the service layer**.

Each service class has a corresponding test class:

| Service | Test Class |
|---------|-----------|
| `SaleService` | `SaleServiceTest` |
| `CheckoutService` | `CheckoutServiceTest` |
| `ReturnService` | `ReturnServiceTest` |
| `ReceiptService` | `ReceiptServiceTest` |
| `ProductService` | `ProductServiceTest` |
| `CustomerService` | `CustomerServiceTest` |
| `FreezeExpiryScheduler` | `FreezeExpirySchedulerTest` |

Key unit test scenarios:
- Happy path for each service method.
- All exception paths (invalid state, not found, insufficient stock, credit denied).
- Monetary calculation correctness (BigDecimal precision).
- State transition enforcement (all valid and invalid transitions).
- Freeze expiry logic (sales expired vs. not expired).

### Integration Tests (JUnit 5 + H2 + WireMock)

Target: **80%+ overall line coverage**.

Integration test classes:

| Test Class | Scope |
|-----------|-------|
| `SaleControllerIT` | Full sale lifecycle via HTTP |
| `CheckoutControllerIT` | Checkout with CASH and CREDIT |
| `ReturnControllerIT` | Full and partial returns |
| `ProductControllerIT` | Product search with WireMock |
| `CustomerControllerIT` | Customer search with WireMock |
| `FreezeExpiryIT` | Scheduler expiry with time manipulation |

WireMock stubs simulate:
- Product API: barcode lookup, name search, stock check (success, 404, 503).
- Customer API: document lookup, name search (success, 404, 503, DENIED credit).

Integration tests use `@SpringBootTest(webEnvironment = RANDOM_PORT)` with `TestRestTemplate` or `MockMvc`.

### Coverage Enforcement

JaCoCo is configured in `pom.xml` with:
- Minimum overall line coverage: 80%.
- Minimum service layer line coverage: 90%.
- Build fails if coverage thresholds are not met.

```xml
<rule>
  <element>BUNDLE</element>
  <limits>
    <limit>
      <counter>LINE</counter>
      <value>COVEREDRATIO</value>
      <minimum>0.80</minimum>
    </limit>
  </limits>
</rule>
```

---

## Configuration Properties

```yaml
# application.yml
spring:
  datasource:
    url: jdbc:h2:mem:posdb
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: create-drop
    show-sql: false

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

---

## Security Considerations

- The API does not implement authentication in this version (POS terminal is assumed to be on a trusted internal network).
- Input validation is enforced via Bean Validation (`@Valid`, `@NotNull`, `@Min`, etc.) on all request DTOs.
- SQL injection is prevented by using Spring Data JPA with parameterized queries.
- Stack traces are never exposed in error responses.
- External API base URLs are configurable and not hardcoded.
