---
description: "Use when implementing or modifying the EongwChannel class. Covers connection lifecycle, token refresh, operation implementation, and integration with FlowConnect interfaces."
applyTo: "src/main/java/com/flow/connect/eongw/EongwChannel.java"
---

# EongwChannel Implementation Guidelines

## Connection Lifecycle

The channel must follow this lifecycle:

1. **Construction**: Initialize clients (`FediamAuthClient`, `CallbackUrlManager`, `SignatureVerifier`)
2. **Connect**: 
   - Validate credentials are not null
   - Call `refreshAccessToken()` to obtain initial token
   - Validate callback URL if configured
   - Set `isConnected = true`
3. **Operations** (push/pull/query):
   - Check `isConnected()` before proceeding
   - Call `ensureValidAccessToken()` to refresh if needed
   - Perform operation
   - Return result with metadata
4. **Disconnect** (optional): Clear token state

## Token Refresh Pattern

```java
private void refreshAccessToken(ChannelConfiguration configuration) throws ChannelException {
    String token = authClient.getAccessToken(
        configuration.credentials().clientId(),
        configuration.credentials().clientSecret()
    );
    this.accessToken = token;
    // Set expiration: 1 hour minus 60-second buffer
    this.tokenExpiresAt = System.currentTimeMillis() + ((3600 - 60) * 1000);
}

private void ensureValidAccessToken() throws ChannelException {
    if (accessToken == null) {
        throw new ChannelException("Not connected to EONGW. Call connect() first.");
    }
    
    if (System.currentTimeMillis() >= (tokenExpiresAt - TOKEN_REFRESH_BUFFER_MS)) {
        logger.info("Token expiring soon, refreshing...");
        // In production, you'd need stored credentials to refresh
    }
}
```

## Operation Implementation

Each operation (`push`, `pull`, `query`) must:

1. Check connection status
2. Ensure valid token
3. Execute the operation (typically HTTP calls)
4. Return appropriate result type:
   - `OperationResult` for push (include correlationId in metadata)
   - `PullResult` for pull (list of ChannelMessage)
   - `QueryResult` for query (list of matching messages)
5. Catch exceptions and throw `ChannelException` with context

Example pattern:

```java
@Override
protected OperationResult doPush(ChannelMessage message) throws ChannelException {
    logger.debug("Pushing message: {}", message.messageId());
    
    if (!isConnected()) {
        throw new ChannelException("Channel not connected");
    }
    
    ensureValidAccessToken();
    
    try {
        // Perform operation
        String correlationId = sendToCustomsBackend(message);
        
        Map<String, String> metadata = new HashMap<>();
        metadata.put("correlationId", correlationId);
        
        return new OperationResult(true, "Success", metadata);
    } catch (Exception e) {
        throw new ChannelException("Push failed: " + e.getMessage(), e);
    }
}
```

## Callback URL Validation

Validation must occur during `connect()`. Delegate to `CallbackUrlManager` or implement:

```java
protected void validateCallbackUrl(ChannelConfiguration config) throws ChannelException {
    if (config.callbackUrl() == null || config.callbackUrl().isEmpty()) {
        throw new ChannelException("Callback URL cannot be empty");
    }
    
    if (!config.callbackUrl().startsWith("https://")) {
        throw new ChannelException("Callback URL must use HTTPS protocol");
    }
    
    if (config.callbackUrl().length() > 200) {
        throw new ChannelException("Callback URL exceeds 200 characters");
    }
}
```

## Interface Implementation Checklist

When implementing `CommunicationChannel`:

- [ ] `getChannelId()` returns "EONGW"
- [ ] `connect(config)` validates credentials, obtains token, validates callback
- [ ] `push(message)` sends declaration and returns OperationResult with correlationId
- [ ] `pull(request)` retrieves notifications and returns PullResult
- [ ] `query(request)` searches notifications and returns QueryResult
- [ ] `supports(operation)` returns true for PUSH, PULL, QUERY
- [ ] All methods throw `ChannelException` for errors
- [ ] All methods check `isConnected()` before proceeding

## Logging Best Practices

```java
logger.debug("Detailed flow information (trace level)");
logger.info("Significant milestones (connection, operation start)");
logger.warn("Recoverable issues (token refresh, retry)");
logger.error("Operation failures with context", exception);
```

Include correlation IDs and message IDs in logs for traceability.

## Error Handling Pattern

```java
try {
    // Operation
} catch (ChannelException e) {
    throw e;  // Already has context, just rethrow
} catch (Exception e) {
    throw new ChannelException("Operation failed: " + e.getMessage(), e);
}
```

Always include the root cause message and exception object.
