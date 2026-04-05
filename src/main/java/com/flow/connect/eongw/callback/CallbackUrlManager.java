package com.flow.connect.eongw.callback;

import com.flow.connect.exception.ChannelException;
import com.flow.connect.eongw.model.EongwEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages callback URL registrations for push-mode notifications.
 * 
 * Specifications: Message Implementation Guide - EONGW v2.0, Section "Setup of callback URL"
 */
public class CallbackUrlManager {
    private static final Logger logger = LoggerFactory.getLogger(CallbackUrlManager.class);
    
    private static final int SYSTEM_NAME_MAX_LENGTH = 24;
    private static final int CALLBACK_URL_MAX_LENGTH = 200;
    private static final String HTTPS_PROTOCOL = "https://";
    
    private final Map<String, CallbackConfiguration> callbackConfigurations;
    private final EongwEnvironment environment;

    /**
     * Creates a callback manager for production environment.
     */
    public CallbackUrlManager() {
        this(EongwEnvironment.PRODUCTION);
    }

    /**
     * Creates a callback manager for the specified environment.
     */
    public CallbackUrlManager(EongwEnvironment environment) {
        this.callbackConfigurations = new ConcurrentHashMap<>();
        this.environment = environment;
    }

    /**
     * Registers a callback URL for a specific system.
     * 
     * @param systemName System identifier (max 24 characters)
     * @param callbackUrl HTTPS URL where notifications will be sent
     * @param secret SHA key for signature verification (optional)
     * @throws ChannelException if validation fails
     */
    public void registerCallbackUrl(String systemName, String callbackUrl, String secret) 
            throws ChannelException {
        logger.info("Registering callback URL for system: {}", systemName);
        
        // Validate system name
        if (systemName == null || systemName.isEmpty()) {
            throw new ChannelException("System name cannot be empty");
        }
        if (systemName.length() > SYSTEM_NAME_MAX_LENGTH) {
            throw new ChannelException(
                "System name exceeds maximum length of " + SYSTEM_NAME_MAX_LENGTH + " characters"
            );
        }
        
        // Validate callback URL
        if (callbackUrl == null || callbackUrl.isEmpty()) {
            throw new ChannelException("Callback URL cannot be empty");
        }
        if (!callbackUrl.startsWith(HTTPS_PROTOCOL)) {
            throw new ChannelException("Callback URL must use HTTPS protocol");
        }
        try {
            URI parsedUrl = new URI(callbackUrl);
            if (parsedUrl.getPort() != -1) {
                throw new ChannelException(
                    "Callback URL cannot contain explicit port. Only default HTTPS port 443 is allowed"
                );
            }
        } catch (URISyntaxException e) {
            throw new ChannelException("Callback URL is invalid: " + e.getMessage(), e);
        }
        if (callbackUrl.length() > CALLBACK_URL_MAX_LENGTH) {
            throw new ChannelException(
                "Callback URL exceeds maximum length of " + CALLBACK_URL_MAX_LENGTH + " characters"
            );
        }
        
        CallbackConfiguration config = new CallbackConfiguration(systemName, callbackUrl, secret);
        callbackConfigurations.put(systemName, config);
        
        logger.info("Callback URL registered successfully for system: {}", systemName);
    }

    /**
     * Registers a default callback URL (used when system name is not specified in message).
     */
    public void registerDefaultCallbackUrl(String callbackUrl, String secret) 
            throws ChannelException {
        registerCallbackUrl("DEFAULT", callbackUrl, secret);
        logger.info("Default callback URL registered");
    }

    /**
     * Gets the callback configuration for a system.
     * 
     * @param systemName System identifier
     * @return Callback configuration if found, or default configuration if exists
     */
    public CallbackConfiguration getCallbackConfiguration(String systemName) {
        // Try to get specific system configuration
        CallbackConfiguration config = callbackConfigurations.get(systemName);
        
        // Fall back to default if not found
        if (config == null) {
            config = callbackConfigurations.get("DEFAULT");
        }
        
        return config;
    }

    /**
     * Gets all registered callback configurations.
     */
    public Collection<CallbackConfiguration> getAllCallbackConfigurations() {
        return new ArrayList<>(callbackConfigurations.values());
    }

    /**
     * Removes a callback URL registration.
     */
    public void unregisterCallbackUrl(String systemName) {
        callbackConfigurations.remove(systemName);
        logger.info("Callback URL unregistered for system: {}", systemName);
    }

    /**
     * Checks if a callback URL is registered for the given system.
     */
    public boolean hasCallbackUrl(String systemName) {
        return callbackConfigurations.containsKey(systemName) || 
               callbackConfigurations.containsKey("DEFAULT");
    }

    /**
     * Gets the environment this manager is configured for.
     */
    public EongwEnvironment getEnvironment() {
        return environment;
    }

    /**
     * Represents callback configuration for a system.
     */
    public static record CallbackConfiguration(
        String systemName,      // System identifier
        String callbackUrl,     // HTTPS URL for callbacks
        String secret           // SHA key for signature verification
    ) {
    }
}
