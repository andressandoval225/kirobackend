# Configuration Package

This package contains Spring configuration classes for the POS API.

## WebClientConfig

Configures RestClient beans for external API integration with Product API and Customer API.

### Features

- **Product API RestClient**: Configured with base URL and timeout for product lookups
- **Customer API RestClient**: Configured with base URL and timeout for customer lookups
- **Timeout Configuration**: Separate connection and read timeouts for each API

### Configuration Properties

The following properties must be defined in `application.yml`:

```yaml
pos:
  product-api:
    base-url: http://localhost:8081
    timeout-seconds: 3
  customer-api:
    base-url: http://localhost:8082
    timeout-seconds: 3
```

### Bean Names

- `productApiRestClient`: RestClient for Product API
- `customerApiRestClient`: RestClient for Customer API

### Usage in Client Classes

```java
@Service
public class ProductApiClient {
    private final RestClient restClient;
    
    public ProductApiClient(@Qualifier("productApiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }
}
```

### Testing

The WebClientConfig is tested in `WebClientConfigTest.java`, which verifies:
- Both RestClient beans are created
- Beans are separate instances
- Configuration properties are properly injected

## OpenApiConfig

Configures SpringDoc OpenAPI 3.0 for interactive API documentation.

### Features

- **Swagger UI**: Interactive API documentation at `/swagger-ui.html`
- **OpenAPI Spec**: Machine-readable API specification at `/v3/api-docs`

### Configuration Details

- **API Title**: Supermarket POS Sales API
- **Version**: 1.0.0
- **Description**: Comprehensive description of the API's capabilities

### Accessing Documentation

Once the application is running on `http://localhost:8080`:

1. **Swagger UI** (Interactive Documentation):
   - URL: http://localhost:8080/swagger-ui.html
   - Provides a web interface to explore and test all API endpoints
   - Includes request/response schemas and examples

2. **OpenAPI Specification** (JSON):
   - URL: http://localhost:8080/v3/api-docs
   - Machine-readable API specification in OpenAPI 3.0 format
   - Can be imported into tools like Postman, Insomnia, or API clients

### Dependencies

The OpenAPI functionality is provided by:
```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.3.0</version>
</dependency>
```

### Testing

The OpenAPI configuration is tested in `OpenApiConfigTest.java`, which verifies:
- Swagger UI endpoint is accessible
- OpenAPI spec endpoint returns valid JSON
- API metadata (title, version, description) is correctly configured
