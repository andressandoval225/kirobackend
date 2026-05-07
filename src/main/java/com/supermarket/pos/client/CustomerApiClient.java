package com.supermarket.pos.client;

import com.supermarket.pos.dto.external.ExternalCustomerDto;
import com.supermarket.pos.exception.ExternalServiceException;
import com.supermarket.pos.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Client for interacting with the external Customer API.
 * Handles customer lookup by document number and customer search by name.
 * Maps HTTP errors to appropriate domain exceptions.
 */
@Component
public class CustomerApiClient {

    private final RestClient restClient;

    public CustomerApiClient(@Qualifier("customerApiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Retrieves customer details by document number from the Customer API.
     *
     * @param documentNumber the customer document number
     * @return ExternalCustomerDto containing customer details
     * @throws ResourceNotFoundException if the customer is not found (404)
     * @throws ExternalServiceException if the Customer API is unavailable or returns a server error (5xx)
     */
    public ExternalCustomerDto getCustomerByDocument(String documentNumber) {
        try {
            return restClient.get()
                    .uri("/customers/document/{documentNumber}", documentNumber)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new ResourceNotFoundException(
                                    "Customer not found with document number: " + documentNumber);
                        }
                        throw new ExternalServiceException(
                                "Client error from Customer API: " + response.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ExternalServiceException(
                                "Customer API server error: " + response.getStatusCode());
                    })
                    .body(ExternalCustomerDto.class);
        } catch (ResourceNotFoundException | ExternalServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalServiceException(
                    "Failed to communicate with Customer API: " + e.getMessage(), e);
        }
    }

    /**
     * Searches for customers by name in the Customer API.
     *
     * @param name the customer name search term
     * @return List of ExternalCustomerDto matching the search term
     * @throws ExternalServiceException if the Customer API is unavailable or returns a server error (5xx)
     */
    public List<ExternalCustomerDto> searchCustomersByName(String name) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/customers/search")
                            .queryParam("name", name)
                            .build())
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ExternalServiceException(
                                "Customer API server error: " + response.getStatusCode());
                    })
                    .body(new ParameterizedTypeReference<List<ExternalCustomerDto>>() {});
        } catch (ExternalServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalServiceException(
                    "Failed to communicate with Customer API: " + e.getMessage(), e);
        }
    }
}
