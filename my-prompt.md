# Supermarket POS Sales API

I want to build a REST API for a supermarket Point of Sale (POS) system using Java 17 and Spring Boot 3.x.

The API is responsible for managing supermarket sales transactions and integrates with external Product API and Customer API services.

Main features:

* Product search by barcode and product name
* Customer search by name and document number
* Sale creation and management
* Add, update and remove sale items
* Cash and credit payment processing
* Checkout with stock validation
* Sale freezing and resume
* Full and partial returns
* Receipt generation
* Validation and centralized error handling

The system must support the following sale states:

* ACTIVE
* COMPLETED
* CANCELLED
* FROZEN
* RETURNED
* PARTIALLY_RETURNED

Business rules:

* Credit sales require a customer with APPROVED credit status
* Cash sales must calculate change amount
* Checkout validates stock availability before completing sale
* Returned quantity cannot exceed purchased quantity
* Frozen sales expire automatically after configurable timeout
* Monetary calculations must use BigDecimal with 2 decimal precision

Required technologies:

* Java 17
* Spring Boot 3.x
* Spring Data JPA
* H2 database
* PostgreSQL compatible schema
* Swagger/OpenAPI
* JUnit 5
* Mockito
* WireMock
* JaCoCo

Architecture requirements:

* Controllers
* Services
* Repositories
* DTOs
* Entities
* Global exception handling

Testing requirements:

* Unit tests for service layer
* Integration tests using H2 and WireMock
* Minimum 80% line coverage
* 90%+ service layer coverage
