package com.flow.connect.eongw;

import com.flow.connect.AbstractCommunicationChannel;
import com.flow.connect.exception.ChannelException;
import com.flow.connect.model.*;
import com.flow.connect.eongw.auth.FediamAuthClient;
import com.flow.connect.eongw.model.EongwChannelEnvironment;
import com.flow.connect.eongw.model.EongwEnvironment;
import com.flow.connect.eongw.callback.CallbackUrlManager;
import com.flow.connect.eongw.util.SignatureVerifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;

/**
 * Implementation of CommunicationChannel for the Economic Operator Notification Gateway (EONGW).
 * 
 * This channel manages communication with customs backend systems (IDMS, NCTS, AES) through the EONGW
 * service. It supports both push-mode (callbacks) and pull-mode (polling) for receiving responses.
 * 
 * Specifications: Message Implementation Guide - EONGW v2.0
 */
public class EongwChannel extends AbstractCommunicationChannel {
    private static final Logger logger = LoggerFactory.getLogger(EongwChannel.class);
    private static final String CHANNEL_ID = "EONGW";
    private static final String CHANNEL_ENVIRONMENT_PROPERTY = "channelEnvironment";
    private static final String MESSAGE_TYPE_HEADER = "messageType";
    private static final String MESSAGE_TYPE_HEADER_ALT = "Message-Type";
    
    private final FediamAuthClient authClient;
    private final CallbackUrlManager callbackUrlManager;
    private final SignatureVerifier signatureVerifier;
    private final EongwEnvironment environment;
    
    private String accessToken;
    private long tokenExpiresAt;
    private EongwChannelEnvironment channelEnvironment;
    private static final long TOKEN_REFRESH_BUFFER_MS = 60000; // Refresh 1 minute before expiry

    /**
     * Creates a new EONGW channel instance.
     */
    public EongwChannel() {
        super(CHANNEL_ID, ChannelOperation.PUSH, ChannelOperation.PULL, ChannelOperation.QUERY);
        this.authClient = new FediamAuthClient();
        this.callbackUrlManager = new CallbackUrlManager();
        this.signatureVerifier = new SignatureVerifier();
        this.environment = EongwEnvironment.PRODUCTION;
    }

    /**
     * Creates a new EONGW channel instance with specified environment.
     */
    public EongwChannel(EongwEnvironment environment) {
        super(CHANNEL_ID, ChannelOperation.PUSH, ChannelOperation.PULL, ChannelOperation.QUERY);
        this.authClient = new FediamAuthClient(environment);
        this.callbackUrlManager = new CallbackUrlManager(environment);
        this.signatureVerifier = new SignatureVerifier();
        this.environment = environment;
    }

    @Override
    protected void doConnect(ChannelConfiguration configuration) throws ChannelException {
        logger.info("Connecting to EONGW channel with configuration: {}", configuration);
        
        if (configuration.credentials() == null) {
            throw new ChannelException("EONGW requires credentials (client_id, client_secret)");
        }
        
        // Obtain and cache access token
        refreshAccessToken(configuration);

        this.channelEnvironment = resolveChannelEnvironment(configuration);
        
        // Validate callback URL if configured
        if (configuration.callbackUrl() != null) {
            validateCallbackUrl(configuration);
        }
        
        logger.info("Successfully connected to EONGW channel");
    }

    @Override
    protected OperationResult doPush(ChannelMessage message) throws ChannelException {
        logger.debug("Pushing declaration message: {}", message.id());
        
        if (!isConnected()) {
            throw new ChannelException("Channel is not connected. Call connect() first.");
        }
        
        // Ensure token is fresh
        ensureValidAccessToken();
        
        try {
            String messageType = extractMessageType(message.headers());
            String endpoint = channelEnvironment.resolveEndpointForMessageType(messageType);

            // Send declaration to customs backend
            String correlationId = sendDeclaration(message, endpoint, messageType);
            
            logger.info("Declaration pushed successfully with correlationId: {}", correlationId);

            return OperationResult.success(
                ChannelOperation.PUSH,
                correlationId,
                "Declaration sent successfully to customs backend"
            );
        } catch (Exception e) {
            throw new ChannelException("Failed to push declaration: " + e.getMessage(), e);
        }
    }

    @Override
    protected PullResult doPull(PullRequest request) throws ChannelException {
        logger.debug("Pulling notifications with request: {}", request);
        
        if (!isConnected()) {
            throw new ChannelException("Channel is not connected. Call connect() first.");
        }
        
        // Ensure token is fresh
        ensureValidAccessToken();
        
        try {
            // Retrieve notifications from EONGW API
            PullResult result = retrieveNotifications(request);
            
            logger.info("Retrieved {} notifications", result.messages().size());
            return result;
        } catch (Exception e) {
            throw new ChannelException("Failed to pull notifications: " + e.getMessage(), e);
        }
    }

    @Override
    protected QueryResult doQuery(QueryRequest request) throws ChannelException {
        logger.debug("Querying notifications with criteria: {}", request);
        
        if (!isConnected()) {
            throw new ChannelException("Channel is not connected. Call connect() first.");
        }
        
        ensureValidAccessToken();
        
        try {
            // Query notifications by correlation ID or LRN
            QueryResult result = queryNotifications(request);
            
            logger.info("Query returned {} matching records", result.records().size());
            return result;
        } catch (Exception e) {
            throw new ChannelException("Failed to query notifications: " + e.getMessage(), e);
        }
    }

    /**
     * Validates callback URL by registering it with EONGW if in push mode.
     */
    protected void validateCallbackUrl(ChannelConfiguration config) throws ChannelException {
        logger.info("Validating callback URL: {}", config.callbackUrl());
        
        if (config.callbackUrl() == null || config.callbackUrl().isEmpty()) {
            throw new ChannelException("Callback URL cannot be empty");
        }
        
        if (!config.callbackUrl().startsWith("https://")) {
            throw new ChannelException("Callback URL must use HTTPS protocol");
        }
        
        if (config.callbackUrl().length() > 200) {
            throw new ChannelException("Callback URL exceeds maximum length of 200 characters");
        }
        
        logger.info("Callback URL validated successfully");
    }

    /**
     * Refreshes the access token using FEDIAM OAuth2 endpoint.
     */
    private void refreshAccessToken(ChannelConfiguration configuration) throws ChannelException {
        logger.info("Refreshing access token from FEDIAM");
        
        String token = authClient.getAccessToken(
            configuration.credentials().username(),
            configuration.credentials().secret()
        );
        
        this.accessToken = token;
        // Set expiration to 1 hour (3600 seconds) with buffer
        this.tokenExpiresAt = System.currentTimeMillis() + ((3600 - 60) * 1000);
        
        logger.info("Access token refreshed successfully");
    }

    /**
     * Ensures the access token is valid and refreshes it if needed.
     */
    private void ensureValidAccessToken() throws ChannelException {
        if (accessToken == null) {
            throw new ChannelException("Not connected to EONGW. Call connect() first.");
        }

        if (channelEnvironment == null) {
            throw new ChannelException(
                "Channel environment is not configured. Configure property '" +
                CHANNEL_ENVIRONMENT_PROPERTY +
                "' with one of " +
                EongwChannelEnvironment.supportedValues()
            );
        }
        
        if (System.currentTimeMillis() >= (tokenExpiresAt - TOKEN_REFRESH_BUFFER_MS)) {
            logger.info("Access token approaching expiration, refreshing...");
            // Token is about to expire - refresh it
            // Note: In production, you would need to store credentials to refresh
            logger.warn("Token refresh not available without stored credentials");
        }
    }

    /**
     * Sends a declaration to the customs backend through EONGW.
     */
    private String sendDeclaration(ChannelMessage message, String endpoint, String messageType) throws Exception {
        // This would integrate with the customs backend (IDMS, NCTS, AES)
        // For now, return a mock correlation ID
        logger.debug("Sending declaration to endpoint {} for message type {}", endpoint, messageType);
        
        // In a real implementation, this would:
        // 1. Extract the XML declaration from the message
        // 2. Construct appropriately formatted request
        // 3. POST to the customs backend endpoint (specified in ChannelConfiguration)
        // 4. Receive and extract correlationId from response
        
        return "correlation-id-" + System.currentTimeMillis();
    }

    private EongwChannelEnvironment resolveChannelEnvironment(ChannelConfiguration configuration)
            throws ChannelException {
        String configuredValue = configuration.properties().get(CHANNEL_ENVIRONMENT_PROPERTY);
        if (configuredValue == null || configuredValue.isBlank()) {
            throw new ChannelException(
                "Missing required property '" +
                CHANNEL_ENVIRONMENT_PROPERTY +
                "'. Use one of " +
                EongwChannelEnvironment.supportedValues()
            );
        }

        try {
            return EongwChannelEnvironment.fromValue(configuredValue);
        } catch (IllegalArgumentException e) {
            throw new ChannelException(e.getMessage(), e);
        }
    }

    private String extractMessageType(Map<String, String> headers) throws ChannelException {
        if (headers == null || headers.isEmpty()) {
            throw new ChannelException(
                "Missing message headers. '" + MESSAGE_TYPE_HEADER + "' is required to resolve endpoint"
            );
        }

        String messageType = headers.get(MESSAGE_TYPE_HEADER);
        if (messageType == null || messageType.isBlank()) {
            messageType = headers.get(MESSAGE_TYPE_HEADER_ALT);
        }

        if (messageType == null || messageType.isBlank()) {
            throw new ChannelException(
                "Missing message type header. Use '" + MESSAGE_TYPE_HEADER + "' or '" + MESSAGE_TYPE_HEADER_ALT + "'"
            );
        }

        return messageType;
    }

    /**
     * Retrieves notifications from EONGW using pull mode.
     */
    private PullResult retrieveNotifications(PullRequest request) throws Exception {
        logger.debug("Retrieving notifications from EONGW API");
        
        // In a real implementation, this would:
        // 1. Use the accessToken to authenticate
        // 2. Call GET /EO/Notification/OAU/v1/api/v1/b2b/eoNotifications?correlationId=...
        // 3. Parse the JSON response containing notification IDs
        // 4. For each ID, retrieve the full notification
        // 5. Return as PullResult
        
        return new PullResult(Collections.emptyList(), Instant.now());
    }

    /**
     * Queries notifications with specific criteria.
     */
    private QueryResult queryNotifications(QueryRequest request) throws Exception {
        logger.debug("Querying notifications with criteria");
        
        // Similar to retrieveNotifications but with query parameters
        return new QueryResult(Collections.emptyList(), Instant.now());
    }

    /**
     * Verifies a callback signature to ensure message authenticity.
     * 
     * @param signature The X-signature header value
     * @param messageContent The message body as bytes
     * @param secret The secret key configured for the callback
     * @return true if signature is valid
     */
    public boolean verifyCallbackSignature(String signature, byte[] messageContent, String secret) {
        return signatureVerifier.verify(signature, messageContent, secret);
    }

    /**
     * Gets the current access token. For testing purposes only.
     */
    protected String getAccessToken() {
        return accessToken;
    }

    /**
     * Gets the callback URL manager.
     */
    public CallbackUrlManager getCallbackUrlManager() {
        return callbackUrlManager;
    }

    /**
     * Gets the current environment.
     */
    public EongwEnvironment getEnvironment() {
        return environment;
    }

    /**
     * Close the EONGW channel and invalidate the cached access token.
     * Called by the final close() method in AbstractCommunicationChannel.
     */
    @Override
    protected void doClose() throws ChannelException {
        try {
            // Clear the cached access token to prevent use after close
            if (accessToken != null) {
                accessToken = null;
                tokenExpiresAt = 0;
                logger.info("EONGW access token invalidated on channel close");
            }
            // Additional cleanup could be done here if needed in the future
            // (e.g., explicit logout if FediamAuthClient provides such method)
        } catch (Exception e) {
            logger.error("Error during EONGW channel close", e);
            throw new ChannelException("Failed to close EONGW channel", e);
        }
    }
}
