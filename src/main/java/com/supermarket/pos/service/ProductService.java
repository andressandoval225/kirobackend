package com.supermarket.pos.service;

import com.supermarket.pos.client.ProductApiClient;
import com.supermarket.pos.dto.external.ExternalProductDto;
import com.supermarket.pos.dto.response.ProductResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service for product-related operations.
 * Acts as an intermediary between the controller layer and the ProductApiClient,
 * handling the mapping from external DTOs to response DTOs.
 */
@Service
public class ProductService {

    private final ProductApiClient productApiClient;

    public ProductService(ProductApiClient productApiClient) {
        this.productApiClient = productApiClient;
    }

    /**
     * Retrieves product details by barcode.
     *
     * @param barcode the product barcode
     * @return ProductResponse containing product details
     * @throws com.supermarket.pos.exception.ResourceNotFoundException if the product is not found
     * @throws com.supermarket.pos.exception.ExternalServiceException if the Product API is unavailable
     */
    public ProductResponse getProductByBarcode(String barcode) {
        ExternalProductDto externalProduct = productApiClient.getProductByBarcode(barcode);
        return mapToProductResponse(externalProduct);
    }

    /**
     * Searches for products by name.
     *
     * @param name the product name search term
     * @return List of ProductResponse matching the search term
     * @throws com.supermarket.pos.exception.ExternalServiceException if the Product API is unavailable
     */
    public List<ProductResponse> searchProductsByName(String name) {
        List<ExternalProductDto> externalProducts = productApiClient.searchProductsByName(name);
        return externalProducts.stream()
                .map(this::mapToProductResponse)
                .toList();
    }

    /**
     * Maps an ExternalProductDto to a ProductResponse.
     *
     * @param externalProduct the external product DTO
     * @return ProductResponse
     */
    private ProductResponse mapToProductResponse(ExternalProductDto externalProduct) {
        return new ProductResponse(
                externalProduct.barcode(),
                externalProduct.name(),
                externalProduct.description(),
                externalProduct.price(),
                externalProduct.stockQuantity(),
                externalProduct.category()
        );
    }
}
