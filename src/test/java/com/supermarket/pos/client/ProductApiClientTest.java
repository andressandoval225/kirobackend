package com.supermarket.pos.client;

import com.supermarket.pos.dto.external.ExternalProductDto;
import com.supermarket.pos.exception.ExternalServiceException;
import com.supermarket.pos.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ProductApiClient.
 * Tests product lookup, search, and stock queries with various success and error scenarios.
 */
@ExtendWith(MockitoExtension.class)
class ProductApiClientTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec<?> requestHeadersUriSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private ProductApiClient productApiClient;

    @BeforeEach
    void setUp() {
        productApiClient = new ProductApiClient(restClient);
    }

    @Test
    void getProductByBarcode_Success_ReturnsProduct() {
        // Arrange
        String barcode = "1234567890";
        ExternalProductDto expectedProduct = new ExternalProductDto(
                barcode,
                "Test Product",
                "Test Description",
                new BigDecimal("10.99"),
                100,
                "Electronics"
        );

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(ExternalProductDto.class)).thenReturn(expectedProduct);

        // Act
        ExternalProductDto result = productApiClient.getProductByBarcode(barcode);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.barcode()).isEqualTo(barcode);
        assertThat(result.name()).isEqualTo("Test Product");
        assertThat(result.price()).isEqualByComparingTo(new BigDecimal("10.99"));
        assertThat(result.stockQuantity()).isEqualTo(100);

        verify(restClient).get();
        verify(requestHeadersUriSpec).uri("/products/barcode/{barcode}", barcode);
        verify(requestHeadersUriSpec).retrieve();
    }

    @Test
    void getProductByBarcode_NotFound_ThrowsResourceNotFoundException() {
        // Arrange
        String barcode = "9999999999";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            Function<?, ?> statusHandler = invocation.getArgument(1);
            // Simulate 404 error
            throw new ResourceNotFoundException("Product not found with barcode: " + barcode);
        });

        // Act & Assert
        assertThatThrownBy(() -> productApiClient.getProductByBarcode(barcode))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with barcode: " + barcode);

        verify(restClient).get();
    }

    @Test
    void getProductByBarcode_ServerError_ThrowsExternalServiceException() {
        // Arrange
        String barcode = "1234567890";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            // Simulate 5xx error on second onStatus call
            if (invocation.getArgument(0).toString().contains("5xx")) {
                throw new ExternalServiceException("Product API server error: 500");
            }
            return responseSpec;
        });

        // Act & Assert
        assertThatThrownBy(() -> productApiClient.getProductByBarcode(barcode))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Product API server error");

        verify(restClient).get();
    }

    @Test
    void getProductByBarcode_Timeout_ThrowsExternalServiceException() {
        // Arrange
        String barcode = "1234567890";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenThrow(new RuntimeException("Connection timeout"));

        // Act & Assert
        assertThatThrownBy(() -> productApiClient.getProductByBarcode(barcode))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Failed to communicate with Product API");

        verify(restClient).get();
    }

    @Test
    void searchProductsByName_Success_ReturnsProductList() {
        // Arrange
        String searchName = "laptop";
        List<ExternalProductDto> expectedProducts = Arrays.asList(
                new ExternalProductDto("111", "Laptop A", "Description A", new BigDecimal("999.99"), 10, "Electronics"),
                new ExternalProductDto("222", "Laptop B", "Description B", new BigDecimal("1299.99"), 5, "Electronics")
        );

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(any(ParameterizedTypeReference.class))).thenReturn(expectedProducts);

        // Act
        List<ExternalProductDto> result = productApiClient.searchProductsByName(searchName);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).name()).isEqualTo("Laptop A");
        assertThat(result.get(1).name()).isEqualTo("Laptop B");

        verify(restClient).get();
        verify(requestHeadersUriSpec).uri(any(Function.class));
        verify(requestHeadersUriSpec).retrieve();
    }

    @Test
    void searchProductsByName_EmptyResult_ReturnsEmptyList() {
        // Arrange
        String searchName = "nonexistent";
        List<ExternalProductDto> emptyList = List.of();

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(any(ParameterizedTypeReference.class))).thenReturn(emptyList);

        // Act
        List<ExternalProductDto> result = productApiClient.searchProductsByName(searchName);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(restClient).get();
    }

    @Test
    void searchProductsByName_ServerError_ThrowsExternalServiceException() {
        // Arrange
        String searchName = "laptop";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            throw new ExternalServiceException("Product API server error: 503");
        });

        // Act & Assert
        assertThatThrownBy(() -> productApiClient.searchProductsByName(searchName))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Product API server error");

        verify(restClient).get();
    }

    @Test
    void getStockByBarcode_Success_ReturnsStockQuantity() {
        // Arrange
        String barcode = "1234567890";
        Integer expectedStock = 50;

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(Integer.class)).thenReturn(expectedStock);

        // Act
        Integer result = productApiClient.getStockByBarcode(barcode);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(50);

        verify(restClient).get();
        verify(requestHeadersUriSpec).uri("/products/barcode/{barcode}/stock", barcode);
        verify(requestHeadersUriSpec).retrieve();
    }

    @Test
    void getStockByBarcode_NotFound_ThrowsResourceNotFoundException() {
        // Arrange
        String barcode = "9999999999";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            throw new ResourceNotFoundException("Product not found with barcode: " + barcode);
        });

        // Act & Assert
        assertThatThrownBy(() -> productApiClient.getStockByBarcode(barcode))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found with barcode: " + barcode);

        verify(restClient).get();
    }

    @Test
    void getStockByBarcode_ServerError_ThrowsExternalServiceException() {
        // Arrange
        String barcode = "1234567890";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            throw new ExternalServiceException("Product API server error: 500");
        });

        // Act & Assert
        assertThatThrownBy(() -> productApiClient.getStockByBarcode(barcode))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Product API server error");

        verify(restClient).get();
    }

    @Test
    void getStockByBarcode_ZeroStock_ReturnsZero() {
        // Arrange
        String barcode = "1234567890";
        Integer expectedStock = 0;

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(Integer.class)).thenReturn(expectedStock);

        // Act
        Integer result = productApiClient.getStockByBarcode(barcode);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(0);

        verify(restClient).get();
    }
}
