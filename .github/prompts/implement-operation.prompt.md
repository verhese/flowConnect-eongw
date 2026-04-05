---
description: "Use when implementing a new CommunicationChannel operation (beyond PUSH/PULL/QUERY). Covers interface methods, operation result mapping, and integration."
argument-hint: "Operation name (e.g., SUBSCRIBE, BATCH, AGGREGATE) and what it should do"
agent: "agent"
---

# Implement New Channel Operation

Add a new operation to the EongwChannel beyond the standard PUSH/PULL/QUERY.

## Steps

### 1. Define the Operation

Add to `ChannelOperation` enum (from flow-connect-api) if needed, or extend with custom operations:

```java
// If adding to existing enum (unlikely, but possible for subclasses)
public enum CustomOperation {
    BATCH_PUSH,      // Send multiple declarations
    SUBSCRIBE,       // Subscribe to specific notification types
    AGGREGATE,       // Retrieve and aggregate notifications
}
```

### 2. Implement in EongwChannel

Add protected method following the template pattern:

```java
/**
 * Batches multiple declarations for efficiency.
 * 
 * @param messages List of declarations to send
 * @return BatchResult with success count and correlation IDs
 * @throws ChannelException if batch operation fails
 */
protected OperationResult doBatchPush(List<ChannelMessage> messages) throws ChannelException {
    logger.debug("Batch pushing {} messages", messages.size());
    
    if (!isConnected()) {
        throw new ChannelException("Channel not connected");
    }
    
    ensureValidAccessToken();
    
    try {
        List<String> correlationIds = new ArrayList<>();
        int succeeded = 0;
        
        for (ChannelMessage message : messages) {
            try {
                String correlationId = sendToCustomsBackend(message);
                correlationIds.add(correlationId);
                succeeded++;
            } catch (Exception e) {
                logger.warn("Failed to send message {}: {}", message.messageId(), e.getMessage());
            }
        }
        
        Map<String, String> metadata = new HashMap<>();
        metadata.put("succeeded", String.valueOf(succeeded));
        metadata.put("failed", String.valueOf(messages.size() - succeeded));
        metadata.put("correlationIds", String.join(",", correlationIds));
        
        return new OperationResult(
            succeeded == messages.size(),
            String.format("Batch: %d succeeded, %d failed", succeeded, messages.size() - failed),
            metadata
        );
    } catch (Exception e) {
        throw new ChannelException("Batch push failed: " + e.getMessage(), e);
    }
}
```

### 3. Update supports() Method

Update the operation support check:

```java
@Override
public boolean supports(ChannelOperation operation) {
    return operation == ChannelOperation.PUSH ||
           operation == ChannelOperation.PULL ||
           operation == ChannelOperation.QUERY;
    // Add custom operations if applicable
}
```

### 4. Create Public Wrapper (Optional)

If operation is significant, add public method:

```java
public OperationResult batchPush(List<ChannelMessage> messages) throws ChannelException {
    return doBatchPush(messages);
}
```

### 5. Write Unit Tests

Test the new operation in `EongwChannelTest`:

```java
@Test
@DisplayName("Should batch push multiple declarations")
void testBatchPush() throws ChannelException {
    // Setup
    List<ChannelMessage> messages = List.of(
        new ChannelMessage("msg-1", "IE001", xml1.getBytes(), "application/xml"),
        new ChannelMessage("msg-2", "IE001", xml2.getBytes(), "application/xml")
    );
    
    // Execute
    OperationResult result = channel.doBatchPush(messages);
    
    // Assert
    assertTrue(result.isSuccess());
    assertEquals("2", result.metadata().get("succeeded"));
    assertNotNull(result.metadata().get("correlationIds"));
}

@Test
@DisplayName("Should handle partial batch failure gracefully")
void testBatchPushPartialFailure() throws ChannelException {
    // Test with mix of valid and invalid messages
}

@Test
@DisplayName("Should reject batch push without connection")
void testBatchPushWithoutConnection() {
    List<ChannelMessage> messages = List.of(...);
    assertThrows(ChannelException.class, () -> {
        channel.doBatchPush(messages);
    });
}
```

### 6. Update Logging and Error Handling

Include operation-specific logging:

```java
logger.info("Batch operation started: {} messages", messages.size());
logger.debug("Message IDs: {}", 
    messages.stream().map(ChannelMessage::messageId).collect(Collectors.joining(",")));
logger.info("Batch operation completed: {} succeeded, {} failed", succeeded, failed);
```

### 7. Document the Operation

Add to README.md, EXAMPLES.md, and IMPLEMENTATION_GUIDE.md:

```markdown
## BATCH_PUSH Operation

Efficiently send multiple declarations in a single operation.

**Usage**:
```java
List<ChannelMessage> declarations = List.of(msg1, msg2, msg3);
OperationResult result = channel.batchPush(declarations);

String[] correlationIds = result.metadata()
    .get("correlationIds")
    .split(",");
```

**Performance**: Recommended for batches of 10-100 declarations.
**Limitations**: Max batch size is TBD; individual message failures don't stop batch processing.
```

## Result Mapping Guidelines

Map operation results appropriately:

| Operation | Return Type | Key Metadata |
|-----------|-------------|--------------|
| PUSH | OperationResult | correlationId |
| PULL | PullResult | messages list |
| QUERY | QueryResult | matching messages |
| Custom Batch | OperationResult | succeeded, failed, correlationIds |

## Testing Checklist

- [ ] Implementation follows template pattern
- [ ] Error handling is comprehensive
- [ ] Logging is informative
- [ ] Unit tests cover happy and error cases
- [ ] Result metadata is complete
- [ ] Documentation includes usage example
- [ ] Tests pass: `mvn test`

## Integration Checklist

- [ ] Implements CommunicationChannel contract (if applicable)
- [ ] Consistent with existing operation patterns
- [ ] Handles token refresh and connection validation
- [ ] Thread-safe for concurrent calls
- [ ] Performance acceptable for typical use
