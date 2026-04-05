package com.flow.connect.eongw.model;

/**
 * Represents a notification response from EONGW.
 * 
 * Specifications: Message Implementation Guide - EONGW v2.0, Section "Synchronous and asynchronous responses"
 */
public record NotificationResponse(
    String notificationId,           // Unique notification identifier
    String correlationId,            // Correlation ID linking to original declaration
    String messageType,              // Message type (IE428, CC528C, IEx51, etc.)
    String messageContent,           // XML or JSON response message
    String destinationSystem,        // The system this notification is for
    long timestamp,                  // When the notification was generated
    boolean isApproval,              // Whether this is an approval message
    boolean isRefusal,               // Whether this is a refusal message
    boolean isRelease,               // Whether this is a release message
    boolean isRiskControl            // Whether this is a risk/control message
) {
}
