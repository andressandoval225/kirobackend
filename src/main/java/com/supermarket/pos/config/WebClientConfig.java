package com.supermarket.pos.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Configuration class for creating RestClient beans for external API integration.
 * Configures separate RestClient instances for Product API and Customer API with
 * base URLs and timeout settings from application properties.
 */
@Configuration
public class WebClientConfig {

    @Value("${pos.product-api.base-url}")
    private String productApiBaseUrl;

    @Value("${pos.product-api.timeout-seconds:3}")
    private int productApiTimeoutSeconds;

    @Value("${pos.customer-api.base-url}")
    private String customerApiBaseUrl;

    @Value("${pos.customer-api.timeout-seconds:3}")
    private int customerApiTimeoutSeconds;

    /**
     * Creates a RestClient bean for Product API with configured base URL and timeouts.
     *
     * @return RestClient configured for Product API
     */
    @Bean(name = "productApiRestClient")
    public RestClient productApiRestClient() {
        return RestClient.builder()
                .baseUrl(productApiBaseUrl)
                .requestFactory(createRequestFactory(productApiTimeoutSeconds))
                .build();
    }

    /**
     * Creates a RestClient bean for Customer API with configured base URL and timeouts.
     *
     * @return RestClient configured for Customer API
     */
    @Bean(name = "customerApiRestClient")
    public RestClient customerApiRestClient() {
        return RestClient.builder()
                .baseUrl(customerApiBaseUrl)
                .requestFactory(createRequestFactory(customerApiTimeoutSeconds))
                .build();
    }

    /**
     * Creates a ClientHttpRequestFactory with configured connection and read timeouts.
     *
     * @param timeoutSeconds timeout in seconds for both connection and read operations
     * @return configured ClientHttpRequestFactory
     */
    private ClientHttpRequestFactory createRequestFactory(int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMillis = (int) Duration.ofSeconds(timeoutSeconds).toMillis();
        factory.setConnectTimeout(timeoutMillis);
        factory.setReadTimeout(timeoutMillis);
        return factory;
    }
}
