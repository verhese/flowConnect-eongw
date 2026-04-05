package com.flow.connect.eongw.model;

import java.time.LocalDateTime;

/**
 * Represents a declaration request containing XML message for customs backend.
 * 
 * Specifications: Message Implementation Guide - EONGW v2.0, Section "Constructing a Declaration Request"
 */
public record DeclarationRequest(
    String declarationXml,           // UTF-8 encoded XML declaration
    String messageType,              // Message type (IE001, IEx15, etc.)
    String systemName,               // Sender system identifier (max 24 chars)
    String enterpriseNumber,         // EORI/BCE/KBO number
    String messageRecipient,         // Recipient system (e.g., "NCTS@BE", "IDMS@BE")
    LocalDateTime preparationDateTime,
    String messageIdentification,    // Unique message ID
    String correlationId             // Correlation ID for async response tracking
) {
}
