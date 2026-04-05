package com.flow.connect.eongw;

import com.flow.connect.exception.ChannelException;
import com.flow.connect.eongw.callback.CallbackUrlManager;
import com.flow.connect.eongw.model.EongwEnvironment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Callback URL Manager Tests")
class CallbackUrlManagerTest {
    
    private CallbackUrlManager manager;

    @BeforeEach
    void setUp() {
        manager = new CallbackUrlManager(EongwEnvironment.ACCEPTANCE);
    }

    @Test
    @DisplayName("Should register valid callback URL")
    void testRegisterValidCallbackUrl() throws ChannelException {
        manager.registerCallbackUrl(
            "system1",
            "https://example.com/callback",
            "secret123"
        );
        
        assertTrue(manager.hasCallbackUrl("system1"));
        assertNotNull(manager.getCallbackConfiguration("system1"));
    }

    @Test
    @DisplayName("Should register default callback URL")
    void testRegisterDefaultCallbackUrl() throws ChannelException {
        manager.registerDefaultCallbackUrl(
            "https://example.com/default",
            "secret123"
        );
        
        assertTrue(manager.hasCallbackUrl("ANY_SYSTEM"));
    }

    @Test
    @DisplayName("Should reject empty system name")
    void testRejectEmptySystemName() {
        assertThrows(ChannelException.class, () -> {
            manager.registerCallbackUrl(
                "",
                "https://example.com/callback",
                "secret"
            );
        });
    }

    @Test
    @DisplayName("Should reject empty callback URL")
    void testRejectEmptyCallbackUrl() {
        assertThrows(ChannelException.class, () -> {
            manager.registerCallbackUrl(
                "system1",
                "",
                "secret"
            );
        });
    }

    @Test
    @DisplayName("Should reject non-HTTPS URLs")
    void testRejectHttpUrl() {
        assertThrows(ChannelException.class, () -> {
            manager.registerCallbackUrl(
                "system1",
                "http://example.com/callback",
                "secret"
            );
        });
    }

    @Test
    @DisplayName("Should reject system names exceeding 24 characters")
    void testRejectLongSystemName() {
        String longName = "a".repeat(25);
        
        assertThrows(ChannelException.class, () -> {
            manager.registerCallbackUrl(
                longName,
                "https://example.com/callback",
                "secret"
            );
        });
    }

    @Test
    @DisplayName("Should reject URLs exceeding 200 characters")
    void testRejectLongUrl() {
        String longUrl = "https://" + "a".repeat(200) + ".com";
        
        assertThrows(ChannelException.class, () -> {
            manager.registerCallbackUrl(
                "system1",
                longUrl,
                "secret"
            );
        });
    }

    @Test
    @DisplayName("Should reject URLs with explicit ports")
    void testRejectUrlWithPort() {
        assertThrows(ChannelException.class, () -> {
            manager.registerCallbackUrl(
                "system1",
                "https://example.com:8443/callback",
                "secret"
            );
        });
    }

    @Test
    @DisplayName("Should unregister callback URL")
    void testUnregisterCallbackUrl() throws ChannelException {
        manager.registerCallbackUrl(
            "system1",
            "https://example.com/callback",
            "secret"
        );
        
        assertTrue(manager.hasCallbackUrl("system1"));
        
        manager.unregisterCallbackUrl("system1");
        
        assertFalse(manager.hasCallbackUrl("system1"));
    }

    @Test
    @DisplayName("Should support acceptance environment")
    void testAcceptanceEnvironment() {
        CallbackUrlManager accManager = new CallbackUrlManager(EongwEnvironment.ACCEPTANCE);
        assertEquals(EongwEnvironment.ACCEPTANCE, accManager.getEnvironment());
    }
}
