package com.flow.connect.eongw;

import com.flow.connect.eongw.model.EongwChannelEnvironment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("EONGW Channel Environment Tests")
class EongwChannelEnvironmentTest {

    @Test
    @DisplayName("Should parse channel environment enum values")
    void testFromValue() {
        EongwChannelEnvironment environment = EongwChannelEnvironment.fromValue("ncts_acceptance");
        assertEquals(EongwChannelEnvironment.NCTS_ACCEPTANCE, environment);
    }

    @Test
    @DisplayName("Should resolve message-specific endpoint")
    void testResolveEndpointForKnownMessageType() {
        String endpoint = EongwChannelEnvironment.IDMS_ACCEPTANCE.resolveEndpointForMessageType("IE415");
        assertEquals("https://wsapi-a.minfin.be/IDMS/IMPORT/OAU/v1/b2b/declarations", endpoint);
    }

    @Test
    @DisplayName("Should fall back to default endpoint for unknown message type")
    void testResolveEndpointForUnknownMessageType() {
        String endpoint = EongwChannelEnvironment.AES_ACCEPTANCE.resolveEndpointForMessageType("IEX99");
        assertEquals("https://wsapi-a.minfin.be/AES/EXPORT/OAU/b2b/v1/declaration", endpoint);
    }

    @Test
    @DisplayName("Should reject unsupported enum value")
    void testFromValueRejectsInvalidValue() {
        assertThrows(IllegalArgumentException.class, () -> EongwChannelEnvironment.fromValue("INVALID_ENV"));
    }

    @Test
    @DisplayName("Should reject test environments")
    void testRejectsTestEnvironments() {
        assertThrows(IllegalArgumentException.class, () -> EongwChannelEnvironment.fromValue("NCTS_TEST"));
    }

    @Test
    @DisplayName("NCTS acceptance should use acceptance host")
    void testNctsAcceptanceHostPattern() {
        String endpoint = EongwChannelEnvironment.NCTS_ACCEPTANCE.resolveEndpointForMessageType("IE015");
        assertEquals("https://wsapi-a.minfin.be/NCTS/DEP/OAU/v1/transitDeclarations", endpoint);
    }
}
