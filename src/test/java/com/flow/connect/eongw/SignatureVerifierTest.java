package com.flow.connect.eongw;

import com.flow.connect.eongw.util.SignatureVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Signature Verifier Tests")
class SignatureVerifierTest {
    
    private SignatureVerifier verifier;

    @BeforeEach
    void setUp() {
        verifier = new SignatureVerifier();
    }

    @Test
    @DisplayName("Should generate valid signature with Sha256= prefix")
    void testSignatureGeneration() {
        String secret = "test-secret";
        byte[] content = "test-content".getBytes();
        
        String signature = verifier.generateSignature(secret, content);
        
        assertNotNull(signature);
        assertTrue(signature.startsWith("Sha256="));
    }

    @Test
    @DisplayName("Should recognize valid signature format")
    void testSignatureFormatValidation() {
        String validSignature = "Sha256=abc123def456";
        String invalidSignature = "MD5=abc123def456";
        
        assertTrue(verifier.isValidSignatureFormat(validSignature));
        assertFalse(verifier.isValidSignatureFormat(invalidSignature));
    }

    @Test
    @DisplayName("Should verify matching signatures")
    void testSignatureVerification() {
        String secret = "test-secret";
        byte[] content = "test-content".getBytes();
        
        String signature = verifier.generateSignature(secret, content);
        
        assertTrue(verifier.verify(signature, content, secret));
    }

    @Test
    @DisplayName("Should reject mismatched signatures")
    void testSignatureMismatch() {
        String secret = "test-secret";
        byte[] content = "test-content".getBytes();
        String wrongSignature = "Sha256=wrongsignature";
        
        assertFalse(verifier.verify(wrongSignature, content, secret));
    }

    @Test
    @DisplayName("Should handle null parameters gracefully")
    void testNullParameterHandling() {
        assertFalse(verifier.verify(null, "content".getBytes(), "secret"));
        assertFalse(verifier.verify("signature", null, "secret"));
        assertFalse(verifier.verify("signature", "content".getBytes(), null));
    }
}
