package com.supermarket.pos.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test for OpenAPI configuration.
 * Verifies that Swagger UI and OpenAPI spec endpoints are accessible.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldExposeSwaggerUiEndpoint() throws Exception {
        // Verify Swagger UI HTML page is accessible
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldExposeOpenApiSpecEndpoint() throws Exception {
        // Verify OpenAPI spec JSON is accessible at /v3/api-docs
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value("3.0.1"))
                .andExpect(jsonPath("$.info.title").value("Supermarket POS Sales API"))
                .andExpect(jsonPath("$.info.version").value("1.0.0"))
                .andExpect(jsonPath("$.info.description").exists());
    }

    @Test
    void shouldIncludeApiDescriptionInOpenApiSpec() throws Exception {
        // Verify the API description contains key information
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.description").value(
                        org.hamcrest.Matchers.containsString("REST API for managing supermarket sales transactions")))
                .andExpect(jsonPath("$.info.description").value(
                        org.hamcrest.Matchers.containsString("product lookup")))
                .andExpect(jsonPath("$.info.description").value(
                        org.hamcrest.Matchers.containsString("payment processing")));
    }
}
