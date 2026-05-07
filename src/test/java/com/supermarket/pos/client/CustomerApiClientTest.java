package com.supermarket.pos.client;

import com.supermarket.pos.dto.external.ExternalCustomerDto;
import com.supermarket.pos.enums.CreditStatus;
import com.supermarket.pos.exception.ExternalServiceException;
import com.supermarket.pos.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for CustomerApiClient.
 * Tests customer lookup by document number and search by name with various success and error scenarios.
 */
@ExtendWith(MockitoExtension.class)
class CustomerApiClientTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec<?> requestHeadersUriSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private CustomerApiClient customerApiClient;

    @BeforeEach
    void setUp() {
        customerApiClient = new CustomerApiClient(restClient);
    }

    @Test
    void getCustomerByDocument_Success_ReturnsCustomer() {
        // Arrange
        String documentNumber = "12345678901";
        ExternalCustomerDto expectedCustomer = new ExternalCustomerDto(
                "CUST001",
                "John Doe",
                documentNumber,
                CreditStatus.APPROVED,
                "john.doe@example.com",
                "+1234567890"
        );

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(ExternalCustomerDto.class)).thenReturn(expectedCustomer);

        // Act
        ExternalCustomerDto result = customerApiClient.getCustomerByDocument(documentNumber);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo("CUST001");
        assertThat(result.name()).isEqualTo("John Doe");
        assertThat(result.documentNumber()).isEqualTo(documentNumber);
        assertThat(result.creditStatus()).isEqualTo(CreditStatus.APPROVED);
        assertThat(result.email()).isEqualTo("john.doe@example.com");
        assertThat(result.phone()).isEqualTo("+1234567890");

        verify(restClient).get();
        verify(requestHeadersUriSpec).uri("/customers/document/{documentNumber}", documentNumber);
        verify(requestHeadersUriSpec).retrieve();
    }

    @Test
    void getCustomerByDocument_NotFound_ThrowsResourceNotFoundException() {
        // Arrange
        String documentNumber = "99999999999";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            Function<?, ?> statusHandler = invocation.getArgument(1);
            // Simulate 404 error
            throw new ResourceNotFoundException("Customer not found with document number: " + documentNumber);
        });

        // Act & Assert
        assertThatThrownBy(() -> customerApiClient.getCustomerByDocument(documentNumber))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found with document number: " + documentNumber);

        verify(restClient).get();
    }

    @Test
    void getCustomerByDocument_ServerError_ThrowsExternalServiceException() {
        // Arrange
        String documentNumber = "12345678901";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            // Simulate 5xx error on second onStatus call
            if (invocation.getArgument(0).toString().contains("5xx")) {
                throw new ExternalServiceException("Customer API server error: 500");
            }
            return responseSpec;
        });

        // Act & Assert
        assertThatThrownBy(() -> customerApiClient.getCustomerByDocument(documentNumber))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Customer API server error");

        verify(restClient).get();
    }

    @Test
    void getCustomerByDocument_Timeout_ThrowsExternalServiceException() {
        // Arrange
        String documentNumber = "12345678901";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenThrow(new RuntimeException("Connection timeout"));

        // Act & Assert
        assertThatThrownBy(() -> customerApiClient.getCustomerByDocument(documentNumber))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Failed to communicate with Customer API");

        verify(restClient).get();
    }

    @Test
    void getCustomerByDocument_DeniedCredit_ReturnsCustomerWithDeniedStatus() {
        // Arrange
        String documentNumber = "98765432109";
        ExternalCustomerDto expectedCustomer = new ExternalCustomerDto(
                "CUST002",
                "Jane Smith",
                documentNumber,
                CreditStatus.DENIED,
                "jane.smith@example.com",
                "+9876543210"
        );

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), any(Object.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(ExternalCustomerDto.class)).thenReturn(expectedCustomer);

        // Act
        ExternalCustomerDto result = customerApiClient.getCustomerByDocument(documentNumber);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.creditStatus()).isEqualTo(CreditStatus.DENIED);

        verify(restClient).get();
    }

    @Test
    void searchCustomersByName_Success_ReturnsCustomerList() {
        // Arrange
        String searchName = "John";
        List<ExternalCustomerDto> expectedCustomers = Arrays.asList(
                new ExternalCustomerDto("CUST001", "John Doe", "12345678901", CreditStatus.APPROVED, "john.doe@example.com", "+1234567890"),
                new ExternalCustomerDto("CUST003", "John Smith", "11122233344", CreditStatus.APPROVED, "john.smith@example.com", "+1112223334")
        );

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(any(ParameterizedTypeReference.class))).thenReturn(expectedCustomers);

        // Act
        List<ExternalCustomerDto> result = customerApiClient.searchCustomersByName(searchName);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).name()).isEqualTo("John Doe");
        assertThat(result.get(1).name()).isEqualTo("John Smith");

        verify(restClient).get();
        verify(requestHeadersUriSpec).uri(any(Function.class));
        verify(requestHeadersUriSpec).retrieve();
    }

    @Test
    void searchCustomersByName_EmptyResult_ReturnsEmptyList() {
        // Arrange
        String searchName = "NonexistentName";
        List<ExternalCustomerDto> emptyList = List.of();

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(any(ParameterizedTypeReference.class))).thenReturn(emptyList);

        // Act
        List<ExternalCustomerDto> result = customerApiClient.searchCustomersByName(searchName);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(restClient).get();
    }

    @Test
    void searchCustomersByName_ServerError_ThrowsExternalServiceException() {
        // Arrange
        String searchName = "John";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenAnswer(invocation -> {
            throw new ExternalServiceException("Customer API server error: 503");
        });

        // Act & Assert
        assertThatThrownBy(() -> customerApiClient.searchCustomersByName(searchName))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Customer API server error");

        verify(restClient).get();
    }

    @Test
    void searchCustomersByName_Timeout_ThrowsExternalServiceException() {
        // Arrange
        String searchName = "John";

        when(restClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(Function.class))).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.retrieve()).thenThrow(new RuntimeException("Read timeout"));

        // Act & Assert
        assertThatThrownBy(() -> customerApiClient.searchCustomersByName(searchName))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("Failed to communicate with Customer API");

        verify(restClient).get();
    }
}
