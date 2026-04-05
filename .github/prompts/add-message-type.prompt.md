---
description: "Use when adding support for a new message type (e.g., custom NCTS variants, new customs system). Covers message builder extension, header construction, and testing."
argument-hint: "Message type code (e.g., CC015C, IE001, IEx15) and system name (NCTS, IDMS, AES)"
agent: "agent"
---

# Add Message Type Support

Add support for a new customs message type to the EONGW channel.

## Steps

### 1. Define the Message Type

Add to the appropriate enum or constant in the `model/` package if necessary. Example:

```java
// In DeclarationRequest or a new MessageTypes enum
public static final String NCTS_CC015C = "CC015C";
public static final String IDMS_IE001 = "IE001";
```

### 2. Extend MessageBuilder

Add static helper method to `MessageBuilder` following the pattern:

```java
public static String build<CustomSystem>MessageHeader(DeclarationRequest request) {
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
```

### 3. Update EongwChannel (if needed)

If the message type requires special handling:

```java
// In doPush() or helper methods
if ("CC015C".equals(message.messageType())) {
    // Specific handling for NCTS
    return sendNctsDeclaration(message);
} else if ("IE001".equals(message.messageType())) {
    // Specific handling for IDMS
    return sendIdmsDeclaration(message);
}
```

### 4. Add Tests

Create test cases in `EongwChannelTest` or new test file:

```java
@Test
@DisplayName("Should support new message type CC015C")
void testNewMessageType() throws ChannelException {
    ChannelMessage message = new ChannelMessage(
        "msg-cc015c",
        "CC015C",
        ntsXmlContent.getBytes(UTF_8),
        "application/xml"
    );
    
    OperationResult result = channel.push(message);
    assertTrue(result.isSuccess());
    assertNotNull(result.metadata().get("correlationId"));
}
```

### 5. Update Documentation

Add the message type to:
- `README.md` - Usage section
- `EXAMPLES.md` - New usage example
- `IMPLEMENTATION_GUIDE.md` - Message types table

## Validation Checklist

- [ ] Message builder method added and tested
- [ ] Message type constants defined
- [ ] Channel handles the type correctly
- [ ] Error handling for unsupported fields
- [ ] Test cases cover happy path and error cases
- [ ] Documentation updated
- [ ] Tests pass: `mvn test`
