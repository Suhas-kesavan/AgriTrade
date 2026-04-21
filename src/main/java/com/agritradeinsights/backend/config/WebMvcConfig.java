package com.agritradeinsights.backend.config; // Or your config package

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver; // Import Pageable resolver
import org.springframework.web.method.support.HandlerMethodArgumentResolver; // Import base resolver
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer; // Import configurer interface

import java.util.List;

/**
 * Configures Web MVC components, including setting Pageable sorting parameters
 * to handle snake_case to camelCase conversion.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * Adds custom argument resolvers. Specifically configures the Pageable resolver
     * to translate snake_case sort parameters from the request URL to camelCase
     * property names used in Java entities/DTOs.
     *
     * @param resolvers List of currently registered resolvers.
     */
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        // Create a new Pageable resolver instance
        PageableHandlerMethodArgumentResolver pageableResolver = new PageableHandlerMethodArgumentResolver();

        // Add the configured resolver to the list of resolvers Spring uses
        resolvers.add(pageableResolver);
    }

    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }


}
