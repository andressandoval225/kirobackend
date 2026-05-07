package com.supermarket.pos.controller;

import com.supermarket.pos.dto.response.ProductResponse;
import com.supermarket.pos.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for product-related operations.
 * Provides endpoints for product lookup by barcode and name-based search.
 */
@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product lookup and search operations")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Retrieves a product by its barcode.
     *
     * @param barcode the product barcode
     * @return ProductResponse containing product details
     */
    @GetMapping("/barcode/{barcode}")
    @Operation(
            summary = "Get product by barcode",
            description = "Retrieves product details for the given barcode from the Product API"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "404", description = "Product not found for the given barcode"),
            @ApiResponse(responseCode = "503", description = "Product API is unavailable")
    })
    public ResponseEntity<ProductResponse> getProductByBarcode(
            @Parameter(description = "Product barcode", required = true)
            @PathVariable String barcode) {
        ProductResponse product = productService.getProductByBarcode(barcode);
        return ResponseEntity.ok(product);
    }

    /**
     * Searches for products by name.
     *
     * @param name the product name search term
     * @return List of ProductResponse matching the search term
     */
    @GetMapping("/search")
    @Operation(
            summary = "Search products by name",
            description = "Searches for products matching the given name from the Product API"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Search completed successfully"),
            @ApiResponse(responseCode = "503", description = "Product API is unavailable")
    })
    public ResponseEntity<List<ProductResponse>> searchProductsByName(
            @Parameter(description = "Product name search term", required = true)
            @RequestParam String name) {
        List<ProductResponse> products = productService.searchProductsByName(name);
        return ResponseEntity.ok(products);
    }
}
