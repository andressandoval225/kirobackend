package com.supermarket.pos.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for OpenAPI 3.0 documentation using SpringDoc.
 * Provides interactive API documentation via Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI posApiOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Supermarket POS Sales API")
                        .version("1.0.0")
                        .description("REST API for managing supermarket sales transactions, " +
                                "including product lookup, customer lookup, sale lifecycle management, " +
                                "payment processing, returns, and receipt generation."));
    }
}
