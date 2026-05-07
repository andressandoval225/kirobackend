package com.supermarket.pos.client;

import com.supermarket.pos.dto.external.ExternalProductDto;
import com.supermarket.pos.exception.ExternalServiceException;
import com.supermarket.pos.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Client for interacting with the external Product API.
 * Handles product lookup by barcode, product search by name, and stock queries.
 * Maps HTTP errors to appropriate domain exceptions.
 */
@Component
public class ProductApiClient {

    private final RestClient restClient;

    public ProductApiClient(@Qualifier("productApiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Retrieves product details by barcode from the Product API.
     *
     * @param barcode the product barcode
     * @return ExternalProductDto containing product details
     * @throws ResourceNotFoundException if the product is not found (404)
     * @throws ExternalServiceException if the Product API is unavailable or returns a server error (5xx)
     */
    public ExternalProductDto getProductByBarcode(String barcode) {
        try {
            return restClient.get()
                    .uri("/products/barcode/{barcode}", barcode)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new ResourceNotFoundException(
                                    "Product not found with barcode: " + barcode);
                        }
                        throw new ExternalServiceException(
                                "Client error from Product API: " + response.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ExternalServiceException(
                                "Product API server error: " + response.getStatusCode());
                    })
                    .body(ExternalProductDto.class);
        } catch (ResourceNotFoundException | ExternalServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalServiceException(
                    "Failed to communicate with Product API: " + e.getMessage(), e);
        }
    }

    /**
     * Searches for products by name in the Product API.
     *
     * @param name the product name search term
     * @return List of ExternalProductDto matching the search term
     * @throws ExternalServiceException if the Product API is unavailable or returns a server error (5xx)
     */
    public List<ExternalProductDto> searchProductsByName(String name) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/products/search")
                            .queryParam("name", name)
                            .build())
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ExternalServiceException(
                                "Product API server error: " + response.getStatusCode());
                    })
                    .body(new ParameterizedTypeReference<List<ExternalProductDto>>() {});
        } catch (ExternalServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalServiceException(
                    "Failed to communicate with Product API: " + e.getMessage(), e);
        }
    }

    /**
     * Retrieves current stock quantity for a product by barcode.
     *
     * @param barcode the product barcode
     * @return Integer representing the current stock quantity
     * @throws ResourceNotFoundException if the product is not found (404)
     * @throws ExternalServiceException if the Product API is unavailable or returns a server error (5xx)
     */
    public Integer getStockByBarcode(String barcode) {
        try {
            return restClient.get()
                    .uri("/products/barcode/{barcode}/stock", barcode)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new ResourceNotFoundException(
                                    "Product not found with barcode: " + barcode);
                        }
                        throw new ExternalServiceException(
                                "Client error from Product API: " + response.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ExternalServiceException(
                                "Product API server error: " + response.getStatusCode());
                    })
                    .body(Integer.class);
        } catch (ResourceNotFoundException | ExternalServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalServiceException(
                    "Failed to communicate with Product API: " + e.getMessage(), e);
        }
    }
}
