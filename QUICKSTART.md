# Quick Start Guide

Get up and running with EONGW in 10 minutes.

## Prerequisites

- Java 25+
- Maven 3.6+
- Credentials from FODFIN (client_id, client_secret)
- HTTPS callback URL (for push mode)

## 1. Add Dependency

Add the GitHub Packages repository and dependency to your `pom.xml`
(see [README.md](README.md#build) for authentication details):

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/verhese/*</url>
    </repository>
</repositories>

<dependency>
    <groupId>com.flow.connect</groupId>
    <artifactId>flow-connect-eongw</artifactId>
    <version>0.0.3</version>
</dependency>
```

## 2. Create Channel

```java
import com.flow.connect.eongw.EongwChannel;
import com.flow.connect.eongw.model.EongwEnvironment;
import com.flow.connect.model.*;
import java.util.Map;

// Create channel for testing
EongwChannel channel = new EongwChannel(EongwEnvironment.ACCEPTANCE);

// Create credentials
ChannelCredentials credentials = new ChannelCredentials(
    "your_client_id",
    "your_client_secret",
    null
);

// Create configuration
ChannelConfiguration config = new ChannelConfiguration(
    "EONGW",
    "https://your-domain.com/callback",
    credentials,
    null,
    Map.of("channelEnvironment", "IDMS_ACCEPTANCE")
);

// Connect
channel.connect(config);
```

## 3. Send Declaration

```java
import java.nio.charset.StandardCharsets;
import java.util.Map;

String xml = """
    <IE415>
        <messageSender>myapp@BE0123456789</messageSender>
        <messageRecipient>IDMS@BE</messageRecipient>
        <preparationDateAndTime>2024-04-05T10:30:00</preparationDateAndTime>
        <messageIdentification>msg-1</messageIdentification>
        <messageType>IE415</messageType>
    </IE415>
    """;

ChannelMessage message = new ChannelMessage(
    "msg-id-1",
    xml.getBytes(StandardCharsets.UTF_8),
    Map.of(
        "Content-Type", "application/xml",
        "messageType", "IE415"
    )
);

OperationResult result = channel.push(message);
String correlationId = result.metadata().get("correlationId");
System.out.println("Correlation ID: " + correlationId);
```

## 4. Receive Notifications

### Option A: Push Mode (Callback)

```java
@RestController
@PostMapping("/eongw/callback")
public String handleCallback(
        @RequestHeader("X-signature") String sig,
        @RequestHeader("X-Message-type") String type,
        @RequestHeader("Correlation-id") String corrId,
        @RequestBody String xml) {
    
    // Verify signature
    if (!channel.verifyCallbackSignature(sig, xml.getBytes(), "your_secret")) {
        return "Invalid signature";
    }
    
    // Process notification
    System.out.println("Received " + type + " for " + corrId);
    return "OK";
}
```

### Option B: Pull Mode (Polling)

```java
PullRequest request = new PullRequest(correlationId, null);
PullResult result = channel.pull(request);

for (ChannelMessage msg : result.messages()) {
    System.out.println("Type: " + msg.messageType());
}
```

## 5. Run Tests

```bash
mvn test
```

## Next Steps

- Register callback URL in MyMinfin portal
- Read [EXAMPLES.md](EXAMPLES.md) for complete examples
- Check [IMPLEMENTATION_GUIDE.md](IMPLEMENTATION_GUIDE.md) for architecture details
- Review [README.md](README.md) for full documentation

## Common Issues

| Issue | Solution |
|-------|----------|
| Authentication failed | Verify client_id/secret from FODFIN |
| Callback not received | Ensure HTTPS, whitelist SPF IPs |
| Invalid signature | Check that secret matches registration |
| Connection timeout | Verify network/firewall to fediam.minfin |
| Rate limited (HTTP 429) | Pull mode has 4 req/sec limit |

## Documentation Files

- `README.md` - Full documentation
- `IMPLEMENTATION_GUIDE.md` - Architecture and PDF mapping
- `EXAMPLES.md` - Code examples
- `QUICKSTART.md` - This file

---

**Ready to go!** See [EXAMPLES.md](EXAMPLES.md) for more use cases.
