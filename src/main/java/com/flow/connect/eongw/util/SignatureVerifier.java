package com.flow.connect.eongw.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Verifies message signatures for callback messages from EONGW.
 * 
 * Specifications: Message Implementation Guide - EONGW v2.0, Section "Response message signature"
 * 
 * The X-signature header is calculated using SHA-256 hash of (secret + messageContent)
 * and encoded as Base64 with "Sha256=" prefix.
 */
public class SignatureVerifier {
    private static final Logger logger = LoggerFactory.getLogger(SignatureVerifier.class);
    private static final String SIGNATURE_ALGORITHM = "SHA-256";
    private static final String SIGNATURE_PREFIX = "Sha256=";

    /**
     * Verifies the X-signature header of a callback message.
     * 
     * @param signatureHeader The X-signature header value
     * @param messageContent The message body as bytes
     * @param secret The secret key configured for this callback
     * @return true if signature is valid, false otherwise
     */
    public boolean verify(String signatureHeader, byte[] messageContent, String secret) {
        logger.debug("Verifying message signature");
        
        if (signatureHeader == null || messageContent == null || secret == null) {
            logger.error("Signature verification failed: null parameters");
            return false;
        }
        
        try {
            String expectedSignature = generateSignature(secret, messageContent);
            
            if (expectedSignature.equals(signatureHeader)) {
                logger.debug("Signature verification successful");
                return true;
            } else {
                logger.error(
                    "Signature verification failed. Expected: {}, Received: {}",
                    expectedSignature,
                    signatureHeader
                );
                return false;
            }
        } catch (Exception e) {
            logger.error("Error during signature verification: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Generates the expected signature for message content.
     * 
     * @param secret The secret key
     * @param messageContent The message body as bytes
     * @return The signature string with "Sha256=" prefix
     */
    public String generateSignature(String secret, byte[] messageContent) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance(SIGNATURE_ALGORITHM);
            
            // First update with secret
            messageDigest.update(secret.getBytes(StandardCharsets.UTF_8));
            
            // Then update with message content
            messageDigest.update(messageContent);
            
            // Get the digest
            byte[] signatureBytes = messageDigest.digest();
            
            // Encode to Base64 with prefix
            String base64Signature = Base64.getEncoder().encodeToString(signatureBytes);
            
            return SIGNATURE_PREFIX + base64Signature;
        } catch (Exception e) {
            logger.error("Error generating signature: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate signature", e);
        }
    }

    /**
     * Extracts and validates the algorithm prefix from a signature header.
     * 
     * @param signatureHeader The signature header value
     * @return true if it has the expected "Sha256=" prefix
     */
    public boolean isValidSignatureFormat(String signatureHeader) {
        return signatureHeader != null && signatureHeader.startsWith(SIGNATURE_PREFIX);
    }
}
