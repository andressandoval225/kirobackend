package com.supermarket.pos.service;

import com.supermarket.pos.client.CustomerApiClient;
import com.supermarket.pos.dto.external.ExternalCustomerDto;
import com.supermarket.pos.dto.response.CustomerResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service for customer-related operations.
 * Acts as an intermediary between the controller layer and the CustomerApiClient,
 * handling the mapping from external DTOs to response DTOs.
 */
@Service
public class CustomerService {

    private final CustomerApiClient customerApiClient;

    public CustomerService(CustomerApiClient customerApiClient) {
        this.customerApiClient = customerApiClient;
    }

    /**
     * Retrieves customer details by document number.
     *
     * @param documentNumber the customer document number
     * @return CustomerResponse containing customer details
     * @throws com.supermarket.pos.exception.ResourceNotFoundException if the customer is not found
     * @throws com.supermarket.pos.exception.ExternalServiceException if the Customer API is unavailable
     */
    public CustomerResponse getCustomerByDocument(String documentNumber) {
        ExternalCustomerDto externalCustomer = customerApiClient.getCustomerByDocument(documentNumber);
        return mapToCustomerResponse(externalCustomer);
    }

    /**
     * Searches for customers by name.
     *
     * @param name the customer name search term
     * @return List of CustomerResponse matching the search term
     * @throws com.supermarket.pos.exception.ExternalServiceException if the Customer API is unavailable
     */
    public List<CustomerResponse> searchCustomersByName(String name) {
        List<ExternalCustomerDto> externalCustomers = customerApiClient.searchCustomersByName(name);
        return externalCustomers.stream()
                .map(this::mapToCustomerResponse)
                .toList();
    }

    /**
     * Maps an ExternalCustomerDto to a CustomerResponse.
     *
     * @param externalCustomer the external customer DTO
     * @return CustomerResponse
     */
    private CustomerResponse mapToCustomerResponse(ExternalCustomerDto externalCustomer) {
        return new CustomerResponse(
                externalCustomer.id(),
                externalCustomer.name(),
                externalCustomer.documentNumber(),
                externalCustomer.creditStatus(),
                externalCustomer.email(),
                externalCustomer.phone()
        );
    }
}
