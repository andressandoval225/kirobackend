# Requirements Document

## Introduction

This document defines the requirements for a Supermarket Point of Sale (POS) Sales REST API built with Java 17 and Spring Boot 3.x. The API manages supermarket sales transactions, including product lookup, customer lookup, sale lifecycle management, payment processing, returns, and receipt generation. It integrates with two external services: a Product API (for product and stock data) and a Customer API (for customer and credit data).

## Glossary

- **POS_API**: The Supermarket Point of Sale REST API being specified in this document.
- **Sale**: A transaction record that groups one or more sale items, a payment method, and a final status.
- **Sale_Item**: A line item within a sale, representing a product, its quantity, and its unit price.
- **Product_API**: The external REST service that provides product information and stock availability by barcode or name.
- **Customer_API**: The external REST service that provides customer information and credit status by name or document number.
- **Checkout**: The process of finalising a sale by validating stock, processing payment, and transitioning the sale to COMPLETED status.
- **Receipt**: A structured summary of a completed sale including items, totals, payment method, and change (if applicable).
- **Return**: A post-sale operation that reverses all or part of a completed sale and restores stock.
- **Frozen_Sale**: A sale that has been temporarily suspended and will expire after a configurable timeout.
- **Payment_Method**: Either CASH or CREDIT.
- **Credit_Status**: The approval state of a customer's credit account; valid values are APPROVED and DENIED.
- **Sale_Status**: The lifecycle state of a sale; valid values are ACTIVE, COMPLETED, CANCELLED, FROZEN, RETURNED, and PARTIALLY_RETURNED.
- **BigDecimal**: Java's arbitrary-precision decimal type, used for all monetary values with 2 decimal places.

---

## Requirements

### Requirement 1: Product Search

**User Story:** As a cashier, I want to search for products by barcode or name, so that I can identify the correct product to add to a sale.

#### Acceptance Criteria

1. WHEN a request is received with a valid barcode, THE POS_API SHALL query the Product_API and return the matching product details within 3 seconds.
2. WHEN a request is received with a product name search term, THE POS_API SHALL query the Product_API and return a list of matching products within 3 seconds.
3. IF the Product_API returns no results for the given barcode, THEN THE POS_API SHALL return an HTTP 404 response with a descriptive error message.
4. IF the Product_API is unavailable, THEN THE POS_API SHALL return an HTTP 503 response with a descriptive error message.
5. THE POS_API SHALL expose a GET endpoint at `/api/v1/products/barcode/{barcode}` for barcode-based product lookup.
6. THE POS_API SHALL expose a GET endpoint at `/api/v1/products/search?name={name}` for name-based product search.

---

### Requirement 2: Customer Search

**User Story:** As a cashier, I want to search for customers by name or document number, so that I can associate a customer with a credit sale.

#### Acceptance Criteria

1. WHEN a request is received with a document number, THE POS_API SHALL query the Customer_API and return the matching customer details within 3 seconds.
2. WHEN a request is received with a customer name search term, THE POS_API SHALL query the Customer_API and return a list of matching customers within 3 seconds.
3. IF the Customer_API returns no results for the given document number, THEN THE POS_API SHALL return an HTTP 404 response with a descriptive error message.
4. IF the Customer_API is unavailable, THEN THE POS_API SHALL return an HTTP 503 response with a descriptive error message.
5. THE POS_API SHALL expose a GET endpoint at `/api/v1/customers/document/{documentNumber}` for document-based customer lookup.
6. THE POS_API SHALL expose a GET endpoint at `/api/v1/customers/search?name={name}` for name-based customer search.

---

### Requirement 3: Sale Creation

**User Story:** As a cashier, I want to create a new sale, so that I can begin recording items for a customer transaction.

#### Acceptance Criteria

1. WHEN a POST request is received at `/api/v1/sales`, THE POS_API SHALL create a new sale with status ACTIVE and return the sale details with HTTP 201.
2. THE POS_API SHALL assign a unique identifier to each created sale.
3. THE POS_API SHALL record the creation timestamp of each sale.
4. WHERE a customer identifier is provided in the sale creation request, THE POS_API SHALL associate the customer with the sale.
5. IF the provided customer identifier does not exist in the Customer_API, THEN THE POS_API SHALL return an HTTP 404 response with a descriptive error message.

---

### Requirement 4: Sale Item Management

**User Story:** As a cashier, I want to add, update, and remove items from an active sale, so that I can accurately record what the customer is purchasing.

#### Acceptance Criteria

1. WHEN a POST request is received at `/api/v1/sales/{saleId}/items` with a valid product barcode and quantity, THE POS_API SHALL add the item to the sale and return the updated sale with HTTP 200.
2. WHEN a PUT request is received at `/api/v1/sales/{saleId}/items/{itemId}` with a new quantity, THE POS_API SHALL update the item quantity and recalculate the sale total.
3. WHEN a DELETE request is received at `/api/v1/sales/{saleId}/items/{itemId}`, THE POS_API SHALL remove the item from the sale and recalculate the sale total.
4. WHILE a sale has status ACTIVE or FROZEN, THE POS_API SHALL permit item additions, updates, and removals.
5. IF a request to add or update an item is received for a sale with status other than ACTIVE or FROZEN, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message.
6. IF the product barcode provided in an add-item request does not exist in the Product_API, THEN THE POS_API SHALL return an HTTP 404 response with a descriptive error message.
7. IF a quantity of zero or less is provided in an add or update item request, THEN THE POS_API SHALL return an HTTP 400 response with a descriptive error message.
8. THE POS_API SHALL store the unit price of each item at the time it is added to the sale.
9. THE POS_API SHALL calculate the sale subtotal as the sum of (unit_price × quantity) for all items, using BigDecimal arithmetic with 2 decimal places.

---

### Requirement 5: Sale Retrieval

**User Story:** As a cashier or manager, I want to retrieve sale details, so that I can review the current or historical state of a transaction.

#### Acceptance Criteria

1. WHEN a GET request is received at `/api/v1/sales/{saleId}`, THE POS_API SHALL return the sale details including all items, totals, status, and payment information with HTTP 200.
2. WHEN a GET request is received at `/api/v1/sales` with optional filter parameters, THE POS_API SHALL return a paginated list of sales matching the filters.
3. IF the requested sale identifier does not exist, THEN THE POS_API SHALL return an HTTP 404 response with a descriptive error message.
4. THE POS_API SHALL support filtering sales by status, date range, and customer identifier.

---

### Requirement 6: Checkout and Payment Processing

**User Story:** As a cashier, I want to check out a sale with cash or credit payment, so that I can complete the transaction and update stock.

#### Acceptance Criteria

1. WHEN a POST request is received at `/api/v1/sales/{saleId}/checkout` with payment method CASH and an amount tendered, THE POS_API SHALL validate stock, process the payment, calculate change, and transition the sale to COMPLETED status.
2. WHEN a POST request is received at `/api/v1/sales/{saleId}/checkout` with payment method CREDIT, THE POS_API SHALL validate the associated customer's credit status before processing.
3. IF the payment method is CREDIT and no customer is associated with the sale, THEN THE POS_API SHALL return an HTTP 422 response with a descriptive error message.
4. IF the payment method is CREDIT and the associated customer's Credit_Status is not APPROVED, THEN THE POS_API SHALL return an HTTP 422 response with a descriptive error message.
5. IF the payment method is CASH and the amount tendered is less than the sale total, THEN THE POS_API SHALL return an HTTP 422 response with a descriptive error message.
6. WHEN stock validation is performed during checkout, THE POS_API SHALL query the Product_API for current stock levels for each item in the sale.
7. IF any item in the sale has insufficient stock at checkout time, THEN THE POS_API SHALL return an HTTP 409 Conflict response identifying the out-of-stock products.
8. WHEN a sale is successfully completed, THE POS_API SHALL calculate the change amount as (amount_tendered − sale_total) for CASH payments, using BigDecimal arithmetic with 2 decimal places.
9. IF the sale has status other than ACTIVE or FROZEN at checkout time, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message.
10. THE POS_API SHALL expose a POST endpoint at `/api/v1/sales/{saleId}/checkout` for checkout operations.

---

### Requirement 7: Sale Cancellation

**User Story:** As a cashier, I want to cancel an active sale, so that I can void a transaction that will not be completed.

#### Acceptance Criteria

1. WHEN a POST request is received at `/api/v1/sales/{saleId}/cancel`, THE POS_API SHALL transition the sale to CANCELLED status and return the updated sale with HTTP 200.
2. IF the sale has status other than ACTIVE or FROZEN at cancellation time, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message.

---

### Requirement 8: Sale Freezing and Resumption

**User Story:** As a cashier, I want to freeze and resume a sale, so that I can temporarily suspend a transaction and return to it later.

#### Acceptance Criteria

1. WHEN a POST request is received at `/api/v1/sales/{saleId}/freeze`, THE POS_API SHALL transition the sale to FROZEN status, record the freeze timestamp, and return the updated sale with HTTP 200.
2. WHEN a POST request is received at `/api/v1/sales/{saleId}/resume`, THE POS_API SHALL transition the sale from FROZEN to ACTIVE status and return the updated sale with HTTP 200.
3. IF the sale has status other than ACTIVE when a freeze request is received, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message.
4. IF the sale has status other than FROZEN when a resume request is received, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message.
5. WHILE a sale has status FROZEN and the configurable freeze timeout has elapsed, THE POS_API SHALL automatically transition the sale to CANCELLED status.
6. THE POS_API SHALL read the freeze timeout duration from a configurable application property (`pos.sale.freeze-timeout-minutes`).

---

### Requirement 9: Returns

**User Story:** As a cashier, I want to process full or partial returns on a completed sale, so that I can refund customers for returned items.

#### Acceptance Criteria

1. WHEN a POST request is received at `/api/v1/sales/{saleId}/return` with a list of items and return quantities, THE POS_API SHALL validate the return quantities, create a return record, and update the sale status.
2. IF any return quantity exceeds the original purchased quantity for that item, THEN THE POS_API SHALL return an HTTP 422 response with a descriptive error message.
3. IF the sale has status other than COMPLETED or PARTIALLY_RETURNED when a return request is received, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message.
4. WHEN all items in a sale are fully returned, THE POS_API SHALL transition the sale to RETURNED status.
5. WHEN only some items or partial quantities are returned, THE POS_API SHALL transition the sale to PARTIALLY_RETURNED status.
6. THE POS_API SHALL calculate the refund amount as the sum of (unit_price × return_quantity) for all returned items, using BigDecimal arithmetic with 2 decimal places.

---

### Requirement 10: Receipt Generation

**User Story:** As a cashier, I want to generate a receipt for a completed sale, so that I can provide the customer with a printed or digital record of the transaction.

#### Acceptance Criteria

1. WHEN a GET request is received at `/api/v1/sales/{saleId}/receipt`, THE POS_API SHALL return a structured receipt for the sale.
2. THE POS_API SHALL include in the receipt: sale identifier, sale date and time, list of items with name, quantity, unit price, and line total, subtotal, payment method, amount tendered (for CASH), change amount (for CASH), and sale status.
3. IF the sale has status other than COMPLETED, PARTIALLY_RETURNED, or RETURNED when a receipt request is received, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message.
4. IF the requested sale identifier does not exist, THEN THE POS_API SHALL return an HTTP 404 response with a descriptive error message.

---

### Requirement 11: Sale State Transitions

**User Story:** As a system operator, I want the sale lifecycle to be enforced by the API, so that sales cannot enter invalid states.

#### Acceptance Criteria

1. THE POS_API SHALL enforce the following valid state transitions:
   - ACTIVE → COMPLETED (via checkout)
   - ACTIVE → CANCELLED (via cancel)
   - ACTIVE → FROZEN (via freeze)
   - FROZEN → ACTIVE (via resume)
   - FROZEN → CANCELLED (via cancel or timeout expiry)
   - COMPLETED → RETURNED (via full return)
   - COMPLETED → PARTIALLY_RETURNED (via partial return)
   - PARTIALLY_RETURNED → RETURNED (via return of remaining items)
   - PARTIALLY_RETURNED → PARTIALLY_RETURNED (via additional partial return)
2. IF a state transition is requested that is not in the valid transition set, THEN THE POS_API SHALL return an HTTP 409 response with a descriptive error message indicating the current and requested states.

---

### Requirement 12: Validation and Centralized Error Handling

**User Story:** As an API consumer, I want consistent and descriptive error responses, so that I can handle errors programmatically and display meaningful messages.

#### Acceptance Criteria

1. THE POS_API SHALL return all error responses in a consistent JSON structure containing: `timestamp`, `status`, `error`, `message`, and `path` fields.
2. WHEN a request body fails bean validation, THE POS_API SHALL return an HTTP 400 response listing all validation violations.
3. IF a required path variable or request parameter is missing or malformed, THEN THE POS_API SHALL return an HTTP 400 response with a descriptive error message.
4. THE POS_API SHALL handle all unhandled exceptions through a global exception handler and return an HTTP 500 response with a generic error message, without exposing internal stack traces.
5. THE POS_API SHALL log all errors at the appropriate severity level (WARN for client errors, ERROR for server errors).

---

### Requirement 13: API Documentation

**User Story:** As a developer integrating with the POS API, I want interactive API documentation, so that I can explore and test endpoints without additional tooling.

#### Acceptance Criteria

1. THE POS_API SHALL expose a Swagger UI at `/swagger-ui.html` documenting all endpoints, request schemas, response schemas, and error responses.
2. THE POS_API SHALL expose an OpenAPI 3.0 specification at `/v3/api-docs`.
3. THE POS_API SHALL annotate all endpoints with operation summaries, parameter descriptions, and response code documentation.

---

### Requirement 14: Monetary Precision

**User Story:** As a system operator, I want all monetary calculations to use precise decimal arithmetic, so that rounding errors do not cause financial discrepancies.

#### Acceptance Criteria

1. THE POS_API SHALL represent all monetary values (prices, totals, change, refunds) using BigDecimal with a scale of 2 and HALF_UP rounding mode.
2. THE POS_API SHALL serialize all monetary values in API responses as JSON numbers with exactly 2 decimal places.
3. IF a monetary value is provided in a request with more than 2 decimal places, THEN THE POS_API SHALL return an HTTP 400 response with a descriptive error message.
