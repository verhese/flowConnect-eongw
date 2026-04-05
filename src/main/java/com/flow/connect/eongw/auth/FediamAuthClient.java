package com.flow.connect.eongw.auth;

import com.flow.connect.exception.ChannelException;
import com.flow.connect.eongw.model.EongwEnvironment;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * FEDIAM OAuth2 authentication client for obtaining access tokens.
 * 
 * Specifications: Message Implementation Guide - EONGW v2.0, Section "Retrieving the access token"
 */
public class FediamAuthClient {
    private static final Logger logger = LoggerFactory.getLogger(FediamAuthClient.class);
    
    private static final String ACC_ENDPOINT = 
        "https://fediam-a.minfin.be/sso/oauth2/realms/root/realms/externalws/access_token";
    private static final String PROD_ENDPOINT = 
        "https://fediam.minfin.fgov.be/sso/oauth2/realms/root/realms/externalws/access_token";
    
    private static final String GRANT_TYPE = "client_credentials";
    private static final String SCOPE = "customsb2b";
    
    private final String tokenEndpoint;
    private final ObjectMapper objectMapper;

    /**
     * Creates a FEDIAM client for the production environment.
     */
    public FediamAuthClient() {
        this(EongwEnvironment.PRODUCTION);
    }

    /**
     * Creates a FEDIAM client for the specified environment.
     */
    public FediamAuthClient(EongwEnvironment environment) {
        this.tokenEndpoint = environment == EongwEnvironment.ACCEPTANCE ? ACC_ENDPOINT : PROD_ENDPOINT;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Obtains an access token from FEDIAM using client credentials.
     * 
     * @param clientId The client ID provided by FODFIN
     * @param clientSecret The client secret provided by FODFIN
     * @return The access token
     * @throws ChannelException if token retrieval fails
     */
    public String getAccessToken(String clientId, String clientSecret) throws ChannelException {
        logger.info("Requesting access token from FEDIAM endpoint: {}", tokenEndpoint);
        
        if (clientId == null || clientId.isEmpty() || clientSecret == null || clientSecret.isEmpty()) {
            throw new ChannelException("Client ID and secret cannot be empty");
        }
        
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost request = new HttpPost(tokenEndpoint);
            
            // Set up Basic authentication header
            String credentials = clientId + ":" + clientSecret;
            String encodedCredentials = Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
            );
            request.setHeader("Authorization", "Basic " + encodedCredentials);
            request.setHeader("Content-Type", "application/x-www-form-urlencoded");
            
            // Set up request body
            String requestBody = String.format(
                "grant_type=%s&scope=%s",
                GRANT_TYPE,
                SCOPE
            );
            request.setEntity(new StringEntity(requestBody, StandardCharsets.UTF_8));
            
            logger.debug("Sending authentication request to FEDIAM");
            HttpResponse response = httpClient.execute(request);
            
            if (response.getStatusLine().getStatusCode() != HttpStatus.SC_OK) {
                String responseBody = EntityUtils.toString(response.getEntity());
                throw new ChannelException(
                    "FEDIAM authentication failed with status " + 
                    response.getStatusLine().getStatusCode() + ": " + responseBody
                );
            }
            
            String responseBody = EntityUtils.toString(response.getEntity());
            JsonNode jsonResponse = objectMapper.readTree(responseBody);
            
            String accessToken = jsonResponse.get("access_token").asText();
            long expiresIn = jsonResponse.get("expires_in").asLong();
            
            logger.info("Access token obtained successfully, expires in {} seconds", expiresIn);
            return accessToken;
            
        } catch (ChannelException e) {
            throw e;
        } catch (Exception e) {
            throw new ChannelException("Failed to obtain access token from FEDIAM: " + e.getMessage(), e);
        }
    }
}
