package com.flow.connect.eongw.model;

import java.util.Map;
import java.util.Locale;
import java.util.Set;

/**
 * Typed channel environment profile for EONGW endpoints.
 *
 * Profiles are grouped by customs domain (IDMS, AES, NCTS) and stage
 * (ACCEPTANCE, PRODUCTION). Each profile resolves the target endpoint
 * based on message type.
 */
public enum EongwChannelEnvironment {
    IDMS_ACCEPTANCE(ChannelSystem.IDMS, DeploymentStage.ACCEPTANCE,
        Map.of(
            "IE415", "https://wsapi-a.minfin.be/IDMS/IMPORT/OAU/v1/b2b/declarations",
            "IE414", "https://wsapi-a.minfin.be/IDMS/IMPORT/OAU/v1/b2b/declarations/invalidate",
            "IE432", "https://wsapi-a.minfin.be/IDMS/IMPORT/OAU/v1/b2b/declarations/pn",
            "IE413", "https://wsapi-a.minfin.be/IDMS/IMPORT/OAU/v1/b2b/declarations/amend"
        ),
        "https://wsapi-a.minfin.be/IDMS/IMPORT/OAU/v1/b2b/declarations"
    ),
    IDMS_PRODUCTION(ChannelSystem.IDMS, DeploymentStage.PRODUCTION,
        Map.of(
            "IE415", "https://wsapi.minfin.fgov.be/IDMS/IMPORT/OAU/v1/b2b/declarations",
            "IE414", "https://wsapi.minfin.fgov.be/IDMS/IMPORT/OAU/v1/b2b/declarations/invalidate",
            "IE432", "https://wsapi.minfin.fgov.be/IDMS/IMPORT/OAU/v1/b2b/declarations/pn",
            "IE413", "https://wsapi.minfin.fgov.be/IDMS/IMPORT/OAU/v1/b2b/declarations/amend"
        ),
        "https://wsapi.minfin.fgov.be/IDMS/IMPORT/OAU/v1/b2b/declarations"
    ),

    AES_ACCEPTANCE(ChannelSystem.AES, DeploymentStage.ACCEPTANCE,
        Map.of(
            "IE515", "https://wsapi-a.minfin.be/AES/EXPORT/OAU/b2b/v1/declaration",
            "IE513", "https://wsapi-a.minfin.be/AES/EXPORT/OAU/b2b/v1/declaration/amend",
            "IE514", "https://wsapi-a.minfin.be/AES/EXPORT/OAU/b2b/v1/declaration/invalidate",
            "IE511", "https://wsapi-a.minfin.be/AES/EXPORT/OAU/b2b/v1/declaration/present"
        ),
        "https://wsapi-a.minfin.be/AES/EXPORT/OAU/b2b/v1/declaration"
    ),
    AES_PRODUCTION(ChannelSystem.AES, DeploymentStage.PRODUCTION,
        Map.of(
            "IE515", "https://wsapi.minfin.fgov.be/AES/EXPORT/OAU/b2b/v1/declaration",
            "IE513", "https://wsapi.minfin.fgov.be/AES/EXPORT/OAU/b2b/v1/declaration/amend",
            "IE514", "https://wsapi.minfin.fgov.be/AES/EXPORT/OAU/b2b/v1/declaration/invalidate",
            "IE511", "https://wsapi.minfin.fgov.be/AES/EXPORT/OAU/b2b/v1/declaration/present"
        ),
        "https://wsapi.minfin.fgov.be/AES/EXPORT/OAU/b2b/v1/declaration"
    ),

    NCTS_ACCEPTANCE(ChannelSystem.NCTS, DeploymentStage.ACCEPTANCE,
        Map.of(
            "IE015", "https://wsapi-a.minfin.be/NCTS/DEP/OAU/v1/transitDeclarations",
            "IE013", "https://wsapi-a.minfin.be/NCTS/DEP/OAU/v1/transitDeclarations/amend",
            "IE170", "https://wsapi-a.minfin.be/NCTS/DEP/OAU/v1/transitDeclarations/presentationNotifications",
            "IE014", "https://wsapi-a.minfin.be/NCTS/DEP/OAU/v1/transitDeclarations/invalidations",
            "IE054", "https://wsapi-a.minfin.be/NCTS/DEP/OAU/v1/transitDeclarations/requestOfRelease",
            "IE007", "https://wsapi-a.minfin.be/NCTS/DES/OAU/v1/destination/arrivalNotification",
            "IE044", "https://wsapi-a.minfin.be/NCTS/DES/OAU/v1/destination/unloadingRemarks"
        ),
        "https://wsapi-a.minfin.be/NCTS/DEP/OAU/v1/transitDeclarations"
    ),
    NCTS_PRODUCTION(ChannelSystem.NCTS, DeploymentStage.PRODUCTION,
        Map.of(
            "IE015", "https://wsapi.minfin.fgov.be/NCTS/DEP/OAU/v1/transitDeclarations",
            "IE013", "https://wsapi.minfin.fgov.be/NCTS/DEP/OAU/v1/transitDeclarations/amend",
            "IE170", "https://wsapi.minfin.fgov.be/NCTS/DEP/OAU/v1/transitDeclarations/presentationNotifications",
            "IE014", "https://wsapi.minfin.fgov.be/NCTS/DEP/OAU/v1/transitDeclarations/invalidations",
            "IE054", "https://wsapi.minfin.fgov.be/NCTS/DEP/OAU/v1/transitDeclarations/requestOfRelease",
            "IE007", "https://wsapi.minfin.fgov.be/NCTS/DES/OAU/v1/destination/arrivalNotification",
            "IE044", "https://wsapi.minfin.fgov.be/NCTS/DES/OAU/v1/destination/unloadingRemarks"
        ),
        "https://wsapi.minfin.fgov.be/NCTS/DEP/OAU/v1/transitDeclarations"
    );

    private final ChannelSystem channelSystem;
    private final DeploymentStage deploymentStage;
    private final Map<String, String> messageTypeEndpoints;
    private final String defaultEndpoint;

    EongwChannelEnvironment(
            ChannelSystem channelSystem,
            DeploymentStage deploymentStage,
            Map<String, String> messageTypeEndpoints,
            String defaultEndpoint) {
        this.channelSystem = channelSystem;
        this.deploymentStage = deploymentStage;
        this.messageTypeEndpoints = messageTypeEndpoints;
        this.defaultEndpoint = defaultEndpoint;
    }

    public ChannelSystem channelSystem() {
        return channelSystem;
    }

    public DeploymentStage deploymentStage() {
        return deploymentStage;
    }

    public String resolveEndpointForMessageType(String messageType) {
        if (messageType == null || messageType.isBlank()) {
            return defaultEndpoint;
        }

        String normalized = normalizeMessageType(messageType);
        return messageTypeEndpoints.getOrDefault(normalized, defaultEndpoint);
    }

    public static EongwChannelEnvironment fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Channel environment value cannot be empty");
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (EongwChannelEnvironment environment : values()) {
            if (environment.name().equals(normalized)) {
                return environment;
            }
        }

        throw new IllegalArgumentException(
            "Unsupported channel environment: " + value + ". Supported values: " + supportedValues()
        );
    }

    public static Set<String> supportedValues() {
        return Set.of(
            IDMS_ACCEPTANCE.name(),
            IDMS_PRODUCTION.name(),
            AES_ACCEPTANCE.name(),
            AES_PRODUCTION.name(),
            NCTS_ACCEPTANCE.name(),
            NCTS_PRODUCTION.name()
        );
    }

    private static String normalizeMessageType(String messageType) {
        return messageType.trim().toUpperCase(Locale.ROOT);
    }

    public enum ChannelSystem {
        IDMS,
        AES,
        NCTS
    }

    public enum DeploymentStage {
        ACCEPTANCE,
        PRODUCTION
    }
}
