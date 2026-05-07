package com.supermarket.pos.exception;

import com.supermarket.pos.enums.SaleStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @InjectMocks
    private GlobalExceptionHandler exceptionHandler;

    @Mock
    private HttpServletRequest request;

    private static final String TEST_URI = "/api/v1/sales/123";

    @BeforeEach
    void setUp() {
        when(request.getRequestURI()).thenReturn(TEST_URI);
    }

    @Test
    void handleSaleNotFoundException_shouldReturn404() {
        // Given
        SaleNotFoundException exception = new SaleNotFoundException(123L);

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleSaleNotFoundException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().error()).isEqualTo("Not Found");
        assertThat(response.getBody().message()).contains("Sale not found with ID: 123");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void handleResourceNotFoundException_shouldReturn404() {
        // Given
        ResourceNotFoundException exception = new ResourceNotFoundException("Product not found with barcode: ABC123");

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleResourceNotFoundException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().error()).isEqualTo("Not Found");
        assertThat(response.getBody().message()).contains("Product not found with barcode: ABC123");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleInvalidSaleStateException_shouldReturn409() {
        // Given
        InvalidSaleStateException exception = new InvalidSaleStateException(
                SaleStatus.COMPLETED, 
                SaleStatus.ACTIVE
        );

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInvalidSaleStateException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().error()).isEqualTo("Conflict");
        assertThat(response.getBody().message()).contains("Invalid state transition");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleInsufficientStockException_shouldReturn409() {
        // Given
        InsufficientStockException exception = new InsufficientStockException("ABC123", 5, 10);

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInsufficientStockException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().error()).isEqualTo("Conflict");
        assertThat(response.getBody().message()).contains("Insufficient stock");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleCreditNotApprovedException_shouldReturn422() {
        // Given
        CreditNotApprovedException exception = new CreditNotApprovedException("CUST123", "DENIED");

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleCreditNotApprovedException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(422);
        assertThat(response.getBody().error()).isEqualTo("Unprocessable Entity");
        assertThat(response.getBody().message()).contains("Credit not approved");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleInsufficientPaymentException_shouldReturn422() {
        // Given
        InsufficientPaymentException exception = new InsufficientPaymentException(
                new BigDecimal("50.00"), 
                new BigDecimal("100.00")
        );

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInsufficientPaymentException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(422);
        assertThat(response.getBody().error()).isEqualTo("Unprocessable Entity");
        assertThat(response.getBody().message()).contains("Insufficient payment");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleInvalidReturnQuantityException_shouldReturn422() {
        // Given
        InvalidReturnQuantityException exception = new InvalidReturnQuantityException(1L, 10, 5);

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInvalidReturnQuantityException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(422);
        assertThat(response.getBody().error()).isEqualTo("Unprocessable Entity");
        assertThat(response.getBody().message()).contains("Invalid return quantity");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleExternalServiceException_shouldReturn503() {
        // Given
        ExternalServiceException exception = new ExternalServiceException("Product API is unavailable");

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleExternalServiceException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(503);
        assertThat(response.getBody().error()).isEqualTo("Service Unavailable");
        assertThat(response.getBody().message()).contains("Product API is unavailable");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleMethodArgumentNotValidException_shouldReturn400WithFieldErrors() {
        // Given
        BindingResult bindingResult = mock(BindingResult.class);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(null, bindingResult);
        
        FieldError fieldError1 = new FieldError("createSaleRequest", "barcode", "must not be blank");
        FieldError fieldError2 = new FieldError("createSaleRequest", "quantity", "must be greater than 0");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError1, fieldError2));

        WebRequest webRequest = mock(ServletWebRequest.class);
        when(((ServletWebRequest) webRequest).getRequest()).thenReturn(request);

        // When
        ResponseEntity<Object> response = exceptionHandler.handleMethodArgumentNotValid(
                exception, 
                new HttpHeaders(), 
                HttpStatus.BAD_REQUEST, 
                webRequest
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isInstanceOf(ErrorResponse.class);
        
        ErrorResponse errorResponse = (ErrorResponse) response.getBody();
        assertThat(errorResponse.status()).isEqualTo(400);
        assertThat(errorResponse.error()).isEqualTo("Bad Request");
        assertThat(errorResponse.message()).contains("Validation failed");
        assertThat(errorResponse.message()).contains("barcode: must not be blank");
        assertThat(errorResponse.message()).contains("quantity: must be greater than 0");
        assertThat(errorResponse.path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleConstraintViolationException_shouldReturn400() {
        // Given
        ConstraintViolation<?> violation1 = mock(ConstraintViolation.class);
        ConstraintViolation<?> violation2 = mock(ConstraintViolation.class);
        when(violation1.getMessage()).thenReturn("barcode must not be null");
        when(violation2.getMessage()).thenReturn("quantity must be positive");

        ConstraintViolationException exception = new ConstraintViolationException(
                "Constraint violations", 
                Set.of(violation1, violation2)
        );

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleConstraintViolationException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(400);
        assertThat(response.getBody().error()).isEqualTo("Bad Request");
        assertThat(response.getBody().message()).contains("Constraint violation");
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void handleGenericException_shouldReturn500WithGenericMessage() {
        // Given
        Exception exception = new RuntimeException("Unexpected database error");

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGenericException(exception, request);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(500);
        assertThat(response.getBody().error()).isEqualTo("Internal Server Error");
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred. Please contact support if the problem persists.");
        assertThat(response.getBody().message()).doesNotContain("database error"); // Should not expose internal details
        assertThat(response.getBody().path()).isEqualTo(TEST_URI);
    }

    @Test
    void errorResponse_shouldContainAllRequiredFields() {
        // Given
        SaleNotFoundException exception = new SaleNotFoundException(999L);

        // When
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleSaleNotFoundException(exception, request);

        // Then
        ErrorResponse errorResponse = response.getBody();
        assertThat(errorResponse).isNotNull();
        assertThat(errorResponse.timestamp()).isNotNull();
        assertThat(errorResponse.status()).isPositive();
        assertThat(errorResponse.error()).isNotBlank();
        assertThat(errorResponse.message()).isNotBlank();
        assertThat(errorResponse.path()).isNotBlank();
    }
}
