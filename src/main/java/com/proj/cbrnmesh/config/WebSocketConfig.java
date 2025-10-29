package com.proj.cbrnmesh.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Configures WebSocket communication using STOMP.
 */
@Configuration
@EnableWebSocketMessageBroker // Enables WebSocket message handling, backed by a message broker.
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 1. Enable a simple in-memory message broker
        //    Frontend will subscribe to destinations prefixed with "/topic"
        config.enableSimpleBroker("/topic");

        // 2. Define the "/app" prefix for messages bound for backend @MessageMapping methods
        //    Frontend will send messages to destinations prefixed with "/app"
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 3. Register the WebSocket endpoint
        //    The frontend will connect to "/cbrn-sim-websocket"
        //    .withSockJS() provides fallbacks for browsers that don't support WebSocket.
        registry.addEndpoint("/cbrn-sim-websocket")
                // --- FIX ---
                // Changed .setAllowedOrigins("*") to .setAllowedOriginPatterns("*")
                // This matches the global CORS config and resolves the conflict.
                .setAllowedOriginPatterns("*")
                // --- END FIX ---
                .withSockJS();
    }
}

