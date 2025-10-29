package com.proj.cbrnmesh.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configures Cross-Origin Resource Sharing (CORS) for the application.
 * This is necessary to allow the frontend (even if served from the same origin)
 * to communicate with the WebSocket and REST endpoints.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                // --- FIX ---
                // Changed .allowedOrigins("*") to .allowedOriginPatterns("*")
                // This is the modern way to allow all origins and resolves the conflict.
                .allowedOriginPatterns("*")
                // --- END FIX ---
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false); // Explicitly set credentials to false
    }
}

