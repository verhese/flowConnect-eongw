---
description: "Use when adding new validation rules to CallbackUrlManager or EongwChannel. Covers constraint definition, validation logic, and error messages."
argument-hint: "What to validate: callback URL, system name, declaration content, or custom rule"
agent: "agent"
---

# Add Validation Rule

Add a new validation constraint to the EONGW channel or callback manager.

## Steps

### 1. Define the Constraint

Add as a named constant in the relevant class:

```java
// In CallbackUrlManager
private static final int SYSTEM_NAME_MAX_LENGTH = 24;
private static final int CALLBACK_URL_MAX_LENGTH = 200;
private static final String URL_MIN_CHARS = "https://";

// Or in EongwChannel
private static final int MAX_MESSAGE_SIZE = 10_485_760;  // 10 MB
private static final int MAX_BATCH_SIZE = 1000;
```

### 2. Implement Validation Logic

Add validation method to appropriate class:

```java
public void validateCallbackUrl(String url) throws ChannelException {
    if (url == null || url.isEmpty()) {
        throw new ChannelException("URL cannot be empty");
    }
    
    if (!url.startsWith("https://")) {
        throw new ChannelException(
            "URL must use HTTPS protocol (got: " + 
            url.substring(0, Math.min(10, url.length())) + "...)"
        );
    }
    
    if (url.length() > CALLBACK_URL_MAX_LENGTH) {
        throw new ChannelException(
            String.format(
                "URL exceeds maximum length of %d characters (got %d)",
                CALLBACK_URL_MAX_LENGTH,
                url.length()
            )
        );
    }
}
```

### 3. Call Validation at Entry Points

Validate at the start of public methods:

```java
public void registerCallbackUrl(String systemName, String url, String secret) 
        throws ChannelException {
    logger.info("Validating callback URL for system: {}", systemName);
    validateSystemName(systemName);
    validateCallbackUrl(url);
    validateSecret(secret);
    
    // Proceed with registration
    callbackConfigurations.put(systemName, new CallbackConfiguration(...));
}
```

### 4. Write Comprehensive Tests

Test valid and invalid cases:

```java
@Test
@DisplayName("Should reject empty system name")
void testRejectEmptySystemName() {
    assertThrows(ChannelException.class, () -> {
        manager.registerCallbackUrl("", "https://example.com", "secret");
    });
}

@Test
@DisplayName("Should reject system name exceeding max length")
void testRejectLongSystemName() {
    String longName = "a".repeat(25);
    assertThrows(ChannelException.class, () -> {
        manager.registerCallbackUrl(longName, "https://example.com", "secret");
    });
}

@Test
@DisplayName("Should accept valid system name within limits")
void testAcceptValidSystemName() throws ChannelException {
    manager.registerCallbackUrl(
        "valid-24-char-name",
        "https://example.com",
        "secret"
    );
    assertTrue(manager.hasCallbackUrl("valid-24-char-name"));
}
```

### 5. Update Documentation

Document the constraint in:
- Code comments (why the limit exists)
- README.md Configuration section
- IMPLEMENTATION_GUIDE.md

Example comment:

```java
// HTTPS enforcement per Belgian customs spec (EONGW v2.0, Section "Setup of callback URL")
// HTTP is explicitly rejected for security compliance
if (!url.startsWith("https://")) {
    throw new ChannelException("Callback URL must use HTTPS protocol");
}
```

## Validation Best Practices

1. **Early validation**: Check at method entry, not later
2. **Descriptive errors**: Include what was expected vs. received
3. **Constants**: Use named constants for limits (makes them greppable)
4. **Specification references**: Comment Belgian customs rules that drive constraints
5. **Test both sides**: Valid cases pass, invalid cases throw

## Spec Compliance Constraints

Currently enforced:
- System name: max 24 characters (MyMinfin portal constraint)
- Callback URL: HTTPS only, no ports, max 200 characters
- Message types: Specific codes for NCTS, IDMS, AES
- Token expiry: ~3600 seconds

See `.github/copilot-instructions.md` for full list.

## Testing Checklist

- [ ] Constraint constant defined near usage
- [ ] Validation method has clear error messages
- [ ] Called at all entry points
- [ ] Test cases cover boundary conditions
- [ ] Error messages are user-friendly
- [ ] Tests pass: `mvn test`
- [ ] Documentation updated
