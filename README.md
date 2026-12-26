# FlowConnect EONGW Implementation

## Overview

This project is a Java implementation of the Economic Operator Notification Gateway (EONGW) using the FlowConnect communication channel framework. It provides secure, standards-compliant integration with Belgian customs backend systems (IDMS, NCTS, AES) for submitting declarations and receiving business responses asynchronously.

**Specification**: Message Implementation Guide - Economic Operator Notification Gateway v2.0 (Federal Public Service Finance, Belgium)

## Project Structure

```
src/
├── main/java/com/flow/connect/eongw/
│   ├── EongwChannel.java                 # Main channel implementation
│   ├── auth/
│   │   └── FediamAuthClient.java        # OAuth2 authentication client
│   ├── callback/
│   │   └── CallbackUrlManager.java      # Callback URL registration & management
│   ├── model/
│   │   ├── EongwEnvironment.java        # Environment (ACC/PROD)
│   │   ├── DeclarationRequest.java      # Declaration request model
│   │   └── NotificationResponse.java    # Notification response model
│   └── util/
│       ├── SignatureVerifier.java       # SHA-256 signature verification
│       └── MessageBuilder.java          # Message construction utilities
└── test/java/com/flow/connect/eongw/
    ├── EongwChannelTest.java
    ├── SignatureVerifierTest.java
    └── CallbackUrlManagerTest.java
```

## Features

### Core Functionality

- **Push Mode**: Send declarations to customs backend via callback URLs
- **Pull Mode**: Retrieve notifications via REST API (polling)
- **Query Operations**: Search for specific notifications
- **OAuth2 Authentication**: FEDIAM integration for secure communication
- **Signature Verification**: SHA-256 based message authentication
- **Callback Management**: Register and manage callback URLs for async responses
- **Multi-Environment Support**: Acceptance/Production profiles per customs domain (IDMS, AES, NCTS)

### Specifications Implemented

- ✅ Configuration and credential management
- ✅ Callback URL setup and validation (HTTPS only, ≤200 chars)
- ✅ FEDIAM OAuth2 token retrieval and caching
- ✅ Declaration request construction (NCTS, IDMS formats)
- ✅ Synchronous and asynchronous response handling
- ✅ Message signature verification
- ✅ Pull mode with notification retrieval
- ✅ Query operations with correlation ID and LRN support
- ✅ Performance optimizations (token caching, thread recommendations)
- ✅ Security concerns (firewall, IP whitelisting, signature validation)

## Usage

### Basic Connection Setup

```java
import com.flow.connect.eongw.EongwChannel;
import com.flow.connect.eongw.model.EongwEnvironment;
import com.flow.connect.model.ChannelConfiguration;
import com.flow.connect.model.ChannelCredentials;
import java.util.Map;

// Create EONGW channel
EongwChannel channel = new EongwChannel(EongwEnvironment.PRODUCTION);

// Create credentials (obtained from FODFIN)
ChannelCredentials credentials = new ChannelCredentials(
    "your_client_id",
    "your_client_secret",
    null
);

// Create configuration
ChannelConfiguration config = new ChannelConfiguration(
    "EONGW",
    "https://your-domain.com/callback",  // For push mode
    credentials,
    null,
    Map.of("channelEnvironment", "IDMS_PRODUCTION")
);

// Connect to EONGW
channel.connect(config);
```

### Sending Declarations (Push Mode)

```java
import com.flow.connect.model.ChannelMessage;
import com.flow.connect.model.OperationResult;
import java.nio.charset.StandardCharsets;
import java.util.Map;

// Create declaration message (XML format)
String declarationXml = """
    <IE415>
        <messageSender>systemA@BE0999999999</messageSender>
        <messageRecipient>IDMS@BE</messageRecipient>
        <!-- Declaration details -->
    </IE415>
    """;

ChannelMessage message = new ChannelMessage(
    "msg-unique-id",
    declarationXml.getBytes(StandardCharsets.UTF_8),
    Map.of(
        "Content-Type", "application/xml",
        "messageType", "IE415"
    )
);

// Send declaration
OperationResult result = channel.push(message);
if (result.isSuccess()) {
    String correlationId = result.metadata().get("correlationId");
    System.out.println("Declaration sent, correlation ID: " + correlationId);
}
```

### Receiving Notifications (Pull Mode)

```java
import com.flow.connect.model.PullRequest;
import com.flow.connect.model.PullResult;

// Create pull request for specific correlation ID
PullRequest request = new PullRequest("correlation-id-12345", null);

// Retrieve notifications
PullResult result = channel.pull(request);
for (ChannelMessage notification : result.messages()) {
    System.out.println("Notification: " + notification.messageId());
}
```

### Registering Callback URLs

```java
import com.flow.connect.exception.ChannelException;

// Register callback for specific system
channel.getCallbackUrlManager().registerCallbackUrl(
    "system-a",                              // System identifier (max 24 chars)
    "https://myapp.com/eongw/callback",     // Callback URL (HTTPS only)
    "sha_key_secret_value"                  // Secret for signature verification
);

// Or register default callback
channel.getCallbackUrlManager().registerDefaultCallbackUrl(
    "https://myapp.com/eongw/default",
    "default_secret"
);
```

### Verifying Callback Signatures

```java
// When receiving callback from EONGW
@PostMapping("/eongw/callback")
public ResponseEntity<String> handleEongwCallback(
        @RequestHeader("X-signature") String signature,
        @RequestHeader("X-Message-type") String messageType,
        @RequestHeader("Correlation-id") String correlationId,
        @RequestBody String xmlContent) {
    
    // Verify signature
    boolean isValid = channel.verifyCallbackSignature(
        signature,
        xmlContent.getBytes(StandardCharsets.UTF_8),
        "your_callback_secret"
    );
    
    if (!isValid) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    
    // Process notification
    System.out.println("Valid notification: " + messageType);
    return ResponseEntity.ok("Received");
}
```

## Configuration Requirements

### From FODFIN

Before using this library, you must register with the appropriate customs helpdesk:

| Movement | Helpdesk | Applications |
|----------|----------|--------------|
| Import   | idms.helpdesk@minfin.fed.be | IDMS-H7, IDMS-ALL |
| Export, Exit | aes.helpdesk@minfin.fed.be | AES |
| Transit  | ncts.helpdesk@minfin.fed.be | NCTS P5 |

You'll receive:
- **client_id**: OAuth2 client identifier
- **client_secret**: OAuth2 client secret
- **scope**: e.g., 'customsb2b'

### MyMinfin Portal

Configure callback URLs at:
- **ACC**: https://test-eservices.minfin.be/myminfin-web/pages/public
- **PROD**: https://eservices.minfin.fgov.be/myminfin-web/pages/public

## Security

### IP Whitelisting

Configure your firewall to only accept requests from:
- `144.125.50.213`
- `140.209.235.90`
- `193.191.216.0/25`

### Message Signatures

All callback messages include an `X-signature` header with SHA-256 HMAC:
```
X-signature: Sha256=<base64(SHA256(secret + messageContent))>
```

### HTTPS Enforcement

- All callback URLs must use HTTPS (port 443)
- No explicit port specification allowed
- Maximum URL length: 200 characters

## Performance Considerations

### Token Caching

Access tokens are cached and automatically refreshed when expiring. **Do not request a new token for every declaration**. The recommended approach:
1. Connect once
2. Send multiple declarations with the same token
3. Token is automatically refreshed when approaching expiration

### Thread Pool Size

Use a maximum of **3 threads** for sending declarations to avoid server-side performance issues.

### Queue Sizing

If receiving callbacks, ensure your server can handle at least **2x the rate of declarations sent**:
- If sending 100 msg/sec → absorb 200 msg/sec
- Recommended: store callbacks asynchronously and process them separately

### Pull Mode Throttling

The pull mechanism is throttled at **4 requests/second per trader**. Exceeding this returns:
```json
{
  "code": "QuotaManagement",
  "message": "quota limit exceeded"
}
(HTTP 429)
```

## Message Types

### Supported Operations

| Operation | Mode | Description |
|-----------|------|-------------|
| PUSH | Synchronous | Send declaration, receive acknowledgment immediately |
| PULL | Asynchronous | Retrieve notifications from EONGW API |
| QUERY | Asynchronous | Search notifications by correlation ID or LRN |

### Response Types

| Type | Code | Description |
|------|------|-------------|
| Approval | IEx28 | Declaration approved for processing |
| Refusal | IEx16 | Declaration rejected by customs |
| Release | IEx29 | Goods cleared/released |
| Risk & Control | IEx51+ | Risk analysis or control messages |
| Technical Acknowledge | IE928 | Technical validation passed |
| Technical Error | IE906, IE917 | Validation failed |

### Request Types (Endpoint Routing)

| Domain | Message Types |
|------|------|
| IDMS | IE415, IE414, IE413, IE432 |
| AES | IE515, IE513, IE514, IE511 |
| NCTS | IE015, IE013, IE170, IE014, IE054, IE007, IE044 |

## Retention Policies

| Environment | Retention Period |
|-------------|------------------|
| ACC (Acceptance) | 1 month |
| PROD (Production) | ≥ 5 years |

## Testing

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=EongwChannelTest

# Run with coverage
mvn clean test jacoco:report
```

### Example Tests

The project includes comprehensive tests for:
- Channel connection and operation support
- Callback URL validation and registration
- Signature verification
- Error handling and validation

## Dependencies

- **flow-connect-api**: 0.1.1
- **Apache HttpClient**: 4.5.14
- **Jackson**: 2.15.2
- **SLF4J + Logback**: 2.0.7 / 1.5.32
- **JUnit 5**: 5.9.2

## Build

```bash
# Build the project
mvn clean package

# Install into the local Maven repository (~/.m2/repository)
mvn clean install

# Create JAR file
mvn jar:jar

# Generate Javadoc
mvn javadoc:javadoc
```

`flow-connect-api` is resolved from `~/.m2/repository` (install it first with `mvn clean install`
in a sibling `api` checkout) or from GitHub Packages when authenticated. To consume this module
from another repository, declare the GitHub Packages repository and dependency:

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/verhese/*</url>
    </repository>
</repositories>
```

```xml
<dependency>
    <groupId>com.flow.connect</groupId>
    <artifactId>flow-connect-eongw</artifactId>
    <version>0.0.3</version>
</dependency>
```

In GitHub Actions, `actions/setup-java` configures the `github` server with the workflow token
(grant the consuming repository read access to the packages under **Manage Actions access**).
For local builds, add a `github` server with a classic PAT that has `read:packages` to
`~/.m2/settings.xml`. Pushing a version tag runs `.github/workflows/maven.yml`, which builds,
tests, and publishes the artifact to `https://maven.pkg.github.com/verhese/flowConnect-eongw`.

## Reference Documentation

- **Message Implementation Guide**: See attached PDF (v2.0, 12/11/2024)
- **MyMinfin Portal**: https://eservices.minfin.fgov.be/myminfin-web
- **RMA Portal**: https://iamapps.belgium.be/rma/

## Common Issues

### Authentication Failures
- Verify client_id and client_secret are correct
- Check that the account is registered with customs helpdesk
- Ensure you're using the correct environment (ACC vs PROD)

### Callback Not Receiving Messages
- Verify HTTPS endpoint is accessible and returning 200 OK
- Check firewall rules allow SPF IP addresses
- Verify System Name matches header field in MyMinfin
- Confirm SHA secret matches the configured value

### Throttling Errors
- Pull mode is limited to 4 requests/second
- Implement exponential backoff for pull requests
- Consider switching to push mode for better scalability

## Contributing

This implementation follows the FlowConnect architecture and integrates with the customs backend systems. When extending:

1. Implement the `CommunicationChannel` interface methods
2. Add unit tests for new functionality
3. Follow OAuth2 best practices
4. Maintain security considerations (HTTPS, signatures)
5. Update documentation

## License

As part of the FlowConnect project by Federal Public Service Finance.

## Support

For issues related to:
- **EONGW Technical**: idms.helpdesk@minfin.fed.be
- **Configuration Help**: SpF FIN AADA internet pages

---

**Last Updated**: April 2026  
**Specification Version**: 2.0 (12/11/2024)
