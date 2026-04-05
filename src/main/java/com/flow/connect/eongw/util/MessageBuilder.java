package com.flow.connect.eongw.util;

import com.flow.connect.eongw.model.DeclarationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Utility for constructing EONGW message structures.
 * 
 * Specifications: Message Implementation Guide - EONGW v2.0, Section "Constructing a Declaration Request"
 */
public class MessageBuilder {
    private static final Logger logger = LoggerFactory.getLogger(MessageBuilder.class);
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_DATE_TIME;

    /**
     * Builds a declaration request from the provided parameters.
     */
    public static DeclarationRequest buildDeclarationRequest(
            String declarationXml,
            String systemName,
            String enterpriseNumber,
            String messageType,
            String messageRecipient) {
        
        logger.debug("Building declaration request for message type: {}", messageType);
        
        return new DeclarationRequest(
            declarationXml,
            messageType,
            systemName,
            enterpriseNumber,
            messageRecipient,
            LocalDateTime.now(),
            generateMessageId(),
            generateCorrelationId()
        );
    }

    /**
     * Generates a unique message identifier.
     */
    public static String generateMessageId() {
        return UUID.randomUUID().toString();
    }

    /**
     * Generates a unique correlation identifier.
     */
    public static String generateCorrelationId() {
        return UUID.randomUUID().toString();
    }

    /**
     * Formats a message sender string for NCTS format.
     * Format: systemName@enterpriseNumber
     * 
     * Example: systema@BE0999999999
     */
    public static String formatNctsMessageSender(String systemName, String enterpriseNumber) {
        if (systemName == null || systemName.isEmpty() || 
            enterpriseNumber == null || enterpriseNumber.isEmpty()) {
            throw new IllegalArgumentException("System name and enterprise number cannot be empty");
        }
        return systemName + "@" + enterpriseNumber;
    }

    /**
     * Constructs NCTS message header XML.
     */
    public static String buildNctsMessageHeader(DeclarationRequest request) {
        return String.format(
            """
            <messageSender>%s@%s</messageSender>
            <messageRecipient>%s</messageRecipient>
            <preparationDateAndTime>%s</preparationDateAndTime>
            <messageIdentification>%s</messageIdentification>
            <messageType>%s</messageType>
            """,
            request.systemName(),
            request.enterpriseNumber(),
            request.messageRecipient(),
            request.preparationDateTime().format(ISO_FORMATTER),
            request.messageIdentification(),
            request.messageType()
        );
    }

    /**
     * Constructs IDMS message header XML.
     */
    public static String buildIdmsMessageHeader(DeclarationRequest request) {
        return String.format(
            """
            <MessageHeader>
                <sender>%s@%s</sender>
                <recipient>%s</recipient>
                <messageTimestamp>%s</messageTimestamp>
                <messageId>%s</messageId>
                <messageType>%s</messageType>
            </MessageHeader>
            """,
            request.systemName(),
            request.enterpriseNumber(),
            request.messageRecipient(),
            request.preparationDateTime().format(DateTimeFormatter.ISO_INSTANT),
            request.messageIdentification(),
            request.messageType()
        );
    }

    /**
     * Validates that a declaration request has all required fields.
     */
    public static boolean validateDeclarationRequest(DeclarationRequest request) {
        return request != null &&
               request.declarationXml() != null && !request.declarationXml().isEmpty() &&
               request.systemName() != null && !request.systemName().isEmpty() &&
               request.enterpriseNumber() != null && !request.enterpriseNumber().isEmpty() &&
               request.messageType() != null && !request.messageType().isEmpty() &&
               request.messageRecipient() != null && !request.messageRecipient().isEmpty() &&
               request.preparationDateTime() != null &&
               request.messageIdentification() != null && !request.messageIdentification().isEmpty() &&
               request.correlationId() != null && !request.correlationId().isEmpty();
    }
}
