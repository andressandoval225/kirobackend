# Implementation Tasks

## Task List

### Phase 1: Project Setup and Infrastructure

- [x] 1.1 Initialize Spring Boot 3.x project with Maven
  - Add dependencies: spring-boot-starter-web, spring-boot-starter-data-jpa, spring-boot-starter-validation, spring-boot-starter-webflux (for WebClient), h2, springdoc-openapi-starter-webmvc-ui, lombok, jacoco-maven-plugin, junit-5, mockito-core, wiremock-spring-boot
  - Configure `pom.xml` with JaCoCo plugin and coverage thresholds (80% overall, 90% service layer)
  - Set Java source/target to 17

- [x] 1.2 Configure application properties
  - Create `src/main/resources/application.yml` with H2 datasource, JPA settings, and all `pos.*` configuration properties
  - Create `src/test/resources/application-test.yml` for test profile with WireMock port configuration

- [x] 1.3 Create package structure
  - Create all packages: `config`, `controller`, `service`, `repository`, `entity`, `dto/request`, `dto/response`, `dto/external`, `enums`, `exception`, `client`

- [x] 1.4 Create enums
  - `SaleStatus`: ACTIVE, COMPLETED, CANCELLED, FROZEN, RETURNED, PARTIALLY_RETURNED
  - `PaymentMethod`: CASH, CREDIT
  - `CreditStatus`: APPROVED, DENIED

- [x] 1.5 Configure OpenAPI / Swagger
  - Create `OpenApiConfig.java` with API title, version, and description
  - Verify Swagger UI is accessible at `/swagger-ui.html`
  - Verify OpenAPI spec is accessible at `/v3/api-docs`

---

### Phase 2: Database Entities and Repositories

- [x] 2.1 Create `Sale` entity
    - Fields: id (BIGSERIAL), status, paymentMethod, customerId, terminalId, cashierId, subtotal (NUMERIC 19,2), taxAmount (NUMERIC 19,2), discountAmount (NUMERIC 19,2), total (NUMERIC 19,2), amountTendered, changeAmount, createdAt, updatedAt, frozenAt, completedAt
  - Annotations: `@Entity`, `@Table(name="sale")`, `@EntityListeners(AuditingEntityListener.class)` for timestamps
  - `@OneToMany(mappedBy="sale", cascade=ALL, orphanRemoval=true)` to `SaleItem`
  - `@OneToMany(mappedBy="sale", cascade=ALL)` to `ReturnRecord`

- [x] 2.2 Create `SaleItem` entity
  - Fields: id, sale (ManyToOne), barcode, productName, unitPrice (NUMERIC 19,2), quantity, lineTotal (NUMERIC 19,2)
  - Annotations: `@Entity`, `@Table(name="sale_item")`
  - `@ManyToOne(fetch=LAZY)` to `Sale`

- [x] 2.3 Create `ReturnRecord` entity
  - Fields: id, sale (ManyToOne), saleItem (ManyToOne), returnQuantity, refundAmount (NUMERIC 19,2), returnedAt
  - Annotations: `@Entity`, `@Table(name="return_record")`

- [x] 2.4 Create `SaleRepository`
  - Extend `JpaRepository<Sale, Long>`
  - Add: `findByStatusAndFrozenAtBefore(SaleStatus status, LocalDateTime cutoff)`
  - Add: `findByStatusAndCreatedAtBetween(SaleStatus status, LocalDateTime from, LocalDateTime to, Pageable pageable)`
  - Add: `findByCustomerIdAndStatus(String customerId, SaleStatus status, Pageable pageable)`

- [x] 2.5 Create `SaleItemRepository`
  - Extend `JpaRepository<SaleItem, Long>`
  - Add: `findBySaleId(Long saleId)`

- [x] 2.6 Create `ReturnRepository`
  - Extend `JpaRepository<ReturnRecord, Long>`
  - Add: `findBySaleId(Long saleId)`
  - Add: `sumReturnQuantityBySaleItemId(Long saleItemId)` (using `@Query`)

---

### Phase 3: External API Clients

- [x] 3.1 Create `ExternalProductDto`
  - Fields: barcode, name, description, price (BigDecimal), stockQuantity, category

- [x] 3.2 Create `ExternalCustomerDto`
  - Fields: id, name, documentNumber, creditStatus (CreditStatus enum), email, phone

- [x] 3.3 Configure `WebClientConfig`
  - Create `RestClient` beans for Product API and Customer API
  - Configure base URLs from `pos.product-api.base-url` and `pos.customer-api.base-url`
  - Configure connection and read timeouts from properties

- [x] 3.4 Create `ProductApiClient`
  - Inject `RestClient` for Product API
  - Implement `getProductByBarcode(String barcode): ExternalProductDto`
    - On 404 → throw `ResourceNotFoundException`
    - On 5xx or timeout → throw `ExternalServiceException`
  - Implement `searchProductsByName(String name): List<ExternalProductDto>`
  - Implement `getStockByBarcode(String barcode): Integer`

- [x] 3.5 Create `CustomerApiClient`
  - Inject `RestClient` for Customer API
  - Implement `getCustomerByDocument(String documentNumber): ExternalCustomerDto`
    - On 404 → throw `ResourceNotFoundException`
    - On 5xx or timeout → throw `ExternalServiceException`
  - Implement `searchCustomersByName(String name): List<ExternalCustomerDto>`

---

### Phase 4: Exception Handling

- [x] 4.1 Create custom exception classes
  - `SaleNotFoundException extends RuntimeException`
  - `InvalidSaleStateException extends RuntimeException` (includes current and requested state)
  - `InsufficientStockException extends RuntimeException` (includes product barcode and available quantity)
  - `CreditNotApprovedException extends RuntimeException`
  - `InsufficientPaymentException extends RuntimeException`
  - `InvalidReturnQuantityException extends RuntimeException`
  - `ExternalServiceException extends RuntimeException`
  - `ResourceNotFoundException extends RuntimeException`

- [x] 4.2 Create `ErrorResponse` record
  - Fields: timestamp (LocalDateTime), status (int), error (String), message (String), path (String)

- [x] 4.3 Create `GlobalExceptionHandler`
  - Annotate with `@RestControllerAdvice`
  - Extend `ResponseEntityExceptionHandler`
  - Handle each custom exception with appropriate HTTP status (see design document mapping)
  - Handle `MethodArgumentNotValidException` → 400 with list of field errors
  - Handle `ConstraintViolationException` → 400
  - Handle fallback `Exception` → 500 with generic message (no stack trace)
  - Log WARN for 4xx errors, ERROR for 5xx errors

---

### Phase 5: DTOs

- [x] 5.1 Create request DTOs
    - `CreateSaleRequest`: optional `customerId`, required `terminalId`, required `cashierId`
  - `AddItemRequest`: `@NotBlank barcode`, `@Min(1) quantity`
  - `UpdateItemRequest`: `@Min(1) quantity`
  - `CheckoutRequest`: `@NotNull paymentMethod`, `amountTendered` (BigDecimal, optional for CREDIT)
  - `ReturnRequest`: `@NotEmpty List<ReturnItemRequest> items`
  - `ReturnItemRequest`: `@NotNull itemId`, `@Min(1) returnQuantity`

- [x] 5.2 Create response DTOs
  - `SaleResponse`: id, status, paymentMethod, customerId, subtotal, amountTendered, changeAmount, createdAt, updatedAt, frozenAt, completedAt, items (List<SaleItemResponse>)
  - `SaleItemResponse`: id, barcode, productName, unitPrice, quantity, lineTotal
  - `ProductResponse`: barcode, name, description, price, stockQuantity, category
  - `CustomerResponse`: id, name, documentNumber, creditStatus, email, phone
  - `ReceiptResponse`: saleId, saleDate, items (List<ReceiptItemResponse>), subtotal, paymentMethod, amountTendered, changeAmount, status
  - `ReceiptItemResponse`: productName, barcode, quantity, unitPrice, lineTotal
  - `PagedResponse<T>`: content, page, size, totalElements, totalPages

- [x] 5.3 Configure Jackson for BigDecimal serialization
  - Create custom `BigDecimalSerializer` that always serializes with 2 decimal places
  - Apply to all monetary fields in response DTOs via `@JsonSerialize`

---

### Phase 6: Service Layer

- [x] 6.1 Create `ProductService`
  - Inject `ProductApiClient`
  - `getProductByBarcode(String barcode): ProductResponse`
  - `searchProductsByName(String name): List<ProductResponse>`
  - Map `ExternalProductDto` to `ProductResponse`

- [x] 6.2 Create `CustomerService`
  - Inject `CustomerApiClient`
  - `getCustomerByDocument(String documentNumber): CustomerResponse`
  - `searchCustomersByName(String name): List<CustomerResponse>`
  - Map `ExternalCustomerDto` to `CustomerResponse`

- [x] 6.3 Create `SaleService`
  - Inject `SaleRepository`, `SaleItemRepository`, `ProductApiClient`, `CustomerApiClient`
  - Implement state transition map: `Map<SaleStatus, Set<SaleStatus>>`
  - `createSale(CreateSaleRequest): SaleResponse`
    - Validate customerId via CustomerApiClient if provided
    - Create Sale with status ACTIVE, set createdAt
  - `getSale(Long saleId): SaleResponse`
  - `listSales(SaleStatus status, LocalDate from, LocalDate to, String customerId, Pageable): PagedResponse<SaleResponse>`
  - `addItem(Long saleId, AddItemRequest): SaleResponse`
    - Validate sale status is ACTIVE or FROZEN
    - Fetch product from ProductApiClient
    - Create SaleItem with captured unit price
    - Recalculate subtotal
  - `updateItem(Long saleId, Long itemId, UpdateItemRequest): SaleResponse`
    - Validate sale status is ACTIVE or FROZEN
    - Update quantity and recalculate lineTotal and subtotal
  - `removeItem(Long saleId, Long itemId): SaleResponse`
    - Validate sale status is ACTIVE or FROZEN
    - Remove item and recalculate subtotal
  - `cancelSale(Long saleId): SaleResponse`
    - Validate transition ACTIVE/FROZEN → CANCELLED
  - `freezeSale(Long saleId): SaleResponse`
    - Validate transition ACTIVE → FROZEN
    - Set frozenAt timestamp
  - `resumeSale(Long saleId): SaleResponse`
    - Validate transition FROZEN → ACTIVE
    - Clear frozenAt
  - `getSaleOrThrow(Long saleId): Sale` (private helper)
  - `validateTransition(Sale sale, SaleStatus target)` (private helper, throws `InvalidSaleStateException`)
  - `recalculateSubtotal(Sale sale)` (private helper, uses BigDecimal)

- [x] 6.4 Create `CheckoutService`
  - Inject `SaleRepository`, `ProductApiClient`, `CustomerApiClient`
  - `checkout(Long saleId, CheckoutRequest): SaleResponse`
    - Validate sale status is ACTIVE or FROZEN
    - Validate stock for each item via ProductApiClient
    - If CREDIT: validate customer credit status via CustomerApiClient
    - If CASH: validate amountTendered >= subtotal; calculate changeAmount
    - Transition sale to COMPLETED, set completedAt
    - Save and return SaleResponse

- [x] 6.5 Create `ReturnService`
  - Inject `SaleRepository`, `SaleItemRepository`, `ReturnRepository`
  - `processReturn(Long saleId, ReturnRequest): SaleResponse`
    - Validate sale status is COMPLETED or PARTIALLY_RETURNED
    - For each return item:
      - Fetch SaleItem, validate itemId belongs to sale
      - Calculate already-returned quantity via ReturnRepository
      - Validate returnQuantity + alreadyReturned <= originalQuantity
      - Create ReturnRecord with refundAmount = unitPrice × returnQuantity
    - Determine new sale status: RETURNED if all items fully returned, else PARTIALLY_RETURNED
    - Save all ReturnRecords and updated Sale

- [x] 6.6 Create `ReceiptService`
  - Inject `SaleRepository`
  - `getReceipt(Long saleId): ReceiptResponse`
    - Validate sale status is COMPLETED, PARTIALLY_RETURNED, or RETURNED
    - Build ReceiptResponse from Sale and SaleItems

- [x] 6.7 Create `FreezeExpiryScheduler`
  - Annotate with `@Component`, `@EnableScheduling` on config class
  - Inject `SaleRepository`, `@Value("${pos.sale.freeze-timeout-minutes:120}")`
  - `expireFrozenSales()` annotated with `@Scheduled(fixedRateString = "${pos.sale.freeze-check-interval-ms:60000}")`
    - Query for FROZEN sales where frozenAt < now - timeout
    - Transition each to CANCELLED and save

---

### Phase 7: Controller Layer

- [ ] 7.1 Create `ProductController`
  - `@RestController`, `@RequestMapping("/api/v1/products")`
  - `GET /barcode/{barcode}` → `ProductService.getProductByBarcode`
  - `GET /search?name={name}` → `ProductService.searchProductsByName`
  - Annotate with `@Operation`, `@ApiResponse` for OpenAPI documentation

- [~] 7.2 Create `CustomerController`
  - `@RestController`, `@RequestMapping("/api/v1/customers")`
  - `GET /document/{documentNumber}` → `CustomerService.getCustomerByDocument`
  - `GET /search?name={name}` → `CustomerService.searchCustomersByName`
  - Annotate with OpenAPI documentation

- [~] 7.3 Create `SaleController`
  - `@RestController`, `@RequestMapping("/api/v1/sales")`
  - `POST /` → `SaleService.createSale` (HTTP 201)
  - `GET /` → `SaleService.listSales` (with Pageable and filter params)
  - `GET /{saleId}` → `SaleService.getSale`
  - `POST /{saleId}/items` → `SaleService.addItem`
  - `PUT /{saleId}/items/{itemId}` → `SaleService.updateItem`
  - `DELETE /{saleId}/items/{itemId}` → `SaleService.removeItem`
  - `POST /{saleId}/checkout` → `CheckoutService.checkout`
  - `POST /{saleId}/cancel` → `SaleService.cancelSale`
  - `POST /{saleId}/freeze` → `SaleService.freezeSale`
  - `POST /{saleId}/resume` → `SaleService.resumeSale`
  - `POST /{saleId}/return` → `ReturnService.processReturn`
  - `GET /{saleId}/receipt` → `ReceiptService.getReceipt`
  - Annotate all endpoints with `@Operation`, `@ApiResponse`, `@Parameter` for OpenAPI documentation
  - Use `@Valid` on all `@RequestBody` parameters

---

### Phase 8: Unit Tests

- [~] 8.1 Write `SaleServiceTest`
  - Test `createSale`: happy path with and without customerId
  - Test `createSale`: customer not found → ResourceNotFoundException
  - Test `addItem`: happy path, item added and subtotal recalculated
  - Test `addItem`: invalid sale status → InvalidSaleStateException
  - Test `addItem`: product not found → ResourceNotFoundException
  - Test `addItem`: quantity zero → validation error
  - Test `updateItem`: happy path, lineTotal and subtotal recalculated
  - Test `updateItem`: invalid sale status → InvalidSaleStateException
  - Test `removeItem`: happy path, subtotal recalculated
  - Test `cancelSale`: ACTIVE → CANCELLED, FROZEN → CANCELLED
  - Test `cancelSale`: invalid state → InvalidSaleStateException
  - Test `freezeSale`: ACTIVE → FROZEN, frozenAt set
  - Test `freezeSale`: invalid state → InvalidSaleStateException
  - Test `resumeSale`: FROZEN → ACTIVE, frozenAt cleared
  - Test `resumeSale`: invalid state → InvalidSaleStateException
  - Test `getSale`: not found → SaleNotFoundException
  - Test BigDecimal subtotal precision with multiple items

- [~] 8.2 Write `CheckoutServiceTest`
  - Test CASH checkout: happy path, change calculated correctly
  - Test CASH checkout: insufficient payment → InsufficientPaymentException
  - Test CASH checkout: insufficient stock → InsufficientStockException
  - Test CREDIT checkout: happy path with APPROVED customer
  - Test CREDIT checkout: no customer associated → CreditNotApprovedException
  - Test CREDIT checkout: customer credit DENIED → CreditNotApprovedException
  - Test CREDIT checkout: insufficient stock → InsufficientStockException
  - Test checkout: invalid sale status → InvalidSaleStateException
  - Test checkout: external service unavailable → ExternalServiceException
  - Test BigDecimal change calculation precision

- [~] 8.3 Write `ReturnServiceTest`
  - Test full return: all items returned → sale status RETURNED
  - Test partial return: some items returned → sale status PARTIALLY_RETURNED
  - Test partial return followed by remaining return → sale status RETURNED
  - Test return quantity exceeds purchased → InvalidReturnQuantityException
  - Test return on invalid sale status → InvalidSaleStateException
  - Test refund amount calculation precision (BigDecimal)
  - Test return with invalid itemId (not belonging to sale) → ResourceNotFoundException

- [~] 8.4 Write `ReceiptServiceTest`
  - Test receipt generation for COMPLETED sale
  - Test receipt generation for PARTIALLY_RETURNED sale
  - Test receipt generation for RETURNED sale
  - Test receipt on invalid sale status → InvalidSaleStateException
  - Test receipt for non-existent sale → SaleNotFoundException
  - Test receipt contains correct item details, subtotal, change

- [~] 8.5 Write `ProductServiceTest`
  - Test `getProductByBarcode`: happy path, maps ExternalProductDto to ProductResponse
  - Test `getProductByBarcode`: product not found → ResourceNotFoundException
  - Test `searchProductsByName`: returns list of ProductResponse

- [~] 8.6 Write `CustomerServiceTest`
  - Test `getCustomerByDocument`: happy path, maps ExternalCustomerDto to CustomerResponse
  - Test `getCustomerByDocument`: customer not found → ResourceNotFoundException
  - Test `searchCustomersByName`: returns list of CustomerResponse

- [~] 8.7 Write `FreezeExpirySchedulerTest`
  - Test: expired frozen sales are transitioned to CANCELLED
  - Test: non-expired frozen sales are not affected
  - Test: non-frozen sales are not affected
  - Test: configurable timeout is respected

---

### Phase 9: Integration Tests

- [~] 9.1 Configure WireMock for integration tests
  - Add `@WireMockTest` or configure `WireMockServer` in test base class
  - Create stub helpers for Product API: barcode found, barcode not found, name search, stock check, service unavailable
  - Create stub helpers for Customer API: document found, document not found, name search, DENIED credit, service unavailable

- [~] 9.2 Write `SaleControllerIT`
  - Test full sale lifecycle: create → add items → checkout (CASH) → receipt
  - Test full sale lifecycle: create → add items → checkout (CREDIT) → receipt
  - Test create sale with invalid customerId → 404
  - Test add item to non-existent sale → 404
  - Test add item to COMPLETED sale → 409
  - Test update item quantity → recalculated totals in response
  - Test remove item → recalculated totals in response
  - Test list sales with status filter
  - Test list sales with date range filter
  - Test get sale by ID → 200 with full details
  - Test get non-existent sale → 404

- [~] 9.3 Write `CheckoutControllerIT`
  - Test CASH checkout: correct change in response
  - Test CASH checkout: insufficient payment → 422
 - Test CASH checkout: out-of-stock item → 409 with product details
  - Test CREDIT checkout: APPROVED customer → 200
  - Test CREDIT checkout: DENIED customer → 422
  - Test CREDIT checkout: no customer on sale → 422
  - Test checkout on CANCELLED sale → 409
  - Test checkout when Product API is down → 503

- [~] 9.4 Write `ReturnControllerIT`
  - Test full return via HTTP → sale status RETURNED
  - Test partial return via HTTP → sale status PARTIALLY_RETURNED
  - Test return quantity exceeds purchased → 422
  - Test return on ACTIVE sale → 409
  - Test multiple partial returns until fully returned

- [~] 9.5 Write `ProductControllerIT`
  - Test GET `/api/v1/products/barcode/{barcode}` → 200 with product details (WireMock stub)
  - Test GET `/api/v1/products/barcode/{barcode}` → 404 when not found (WireMock stub)
  - Test GET `/api/v1/products/barcode/{barcode}` → 503 when Product API down (WireMock stub)
  - Test GET `/api/v1/products/search?name={name}` → 200 with list

- [~] 9.6 Write `CustomerControllerIT`
  - Test GET `/api/v1/customers/document/{documentNumber}` → 200 (WireMock stub)
  - Test GET `/api/v1/customers/document/{documentNumber}` → 404 (WireMock stub)
  - Test GET `/api/v1/customers/document/{documentNumber}` → 503 (WireMock stub)
  - Test GET `/api/v1/customers/search?name={name}` → 200 with list

- [~] 9.7 Write `FreezeExpiryIT`
  - Test: create FROZEN sale with frozenAt in the past → scheduler transitions to CANCELLED
  - Test: create FROZEN sale with frozenAt within timeout → scheduler does not cancel
  - Test: resume FROZEN sale before expiry → sale becomes ACTIVE

- [~] 9.8 Write `GlobalExceptionHandlerIT`
  - Test: invalid request body → 400 with field error list
  - Test: missing required path variable → 400
  - Test: malformed JSON body → 400
  - Test: error response structure matches `ErrorResponse` schema (timestamp, status, error, message, path)

---

### Phase 10: Coverage Verification and Documentation

- [~] 10.1 Run JaCoCo coverage report
  - Execute `mvn verify` and review JaCoCo HTML report
  - Confirm overall line coverage ≥ 80%
  - Confirm service layer line coverage ≥ 90%
  - Fix any coverage gaps identified

- [~] 10.2 Verify Swagger UI and OpenAPI spec
  - Start application and confirm Swagger UI loads at `/swagger-ui.html`
  - Confirm all 16 endpoints are documented
  - Confirm request/response schemas are accurate
  - Confirm error response codes are documented for each endpoint

- [~] 10.3 Final integration verification
  - Run full test suite: `mvn test`
  - Confirm all tests pass
  - Confirm no compilation warnings or errors
  - Confirm H2 console accessible at `/h2-console` in dev profile
