# Usage Examples

This document provides practical examples of how to use the EONGW channel implementation.

## Basic Setup

### 1. Initialize the Channel

```java
import com.flow.connect.eongw.EongwChannel;
import com.flow.connect.eongw.model.EongwEnvironment;
import com.flow.connect.model.ChannelConfiguration;
import com.flow.connect.model.ChannelCredentials;

// Create channel for acceptance environment (testing)
EongwChannel channel = new EongwChannel(EongwEnvironment.ACCEPTANCE);

// Create credentials from FODFIN
ChannelCredentials credentials = new ChannelCredentials(
    "your_client_id_from_fodfin",
    "your_client_secret_from_fodfin",
    null
);

// Create configuration
ChannelConfiguration config = new ChannelConfiguration(
    "EONGW",
    "https://your-api.example.com/customs/callback",
    credentials,
    null,
    Map.of("channelEnvironment", "IDMS_ACCEPTANCE")
);

// Connect
channel.connect(config);
```

### 2. Register Callback URL

```java
// Register callback for your system
channel.getCallbackUrlManager().registerCallbackUrl(
    "my-system",                              // 24 char max
    "https://your-api.example.com/callback",  // HTTPS required
    "my-secret-key"                           // For signature verification
);

// Or register a default callback (no system name needed)
channel.getCallbackUrlManager().registerDefaultCallbackUrl(
    "https://your-api.example.com/callback-default",
    "default-secret-key"
);
```

## Sending Declarations

### NCTS Declaration (Transit)

```java
import com.flow.connect.eongw.util.MessageBuilder;
import com.flow.connect.model.ChannelMessage;

// Prepare declaration XML
String declarationXml = """
    <IE015>
        <messageSender>transit-system@BE0123456789</messageSender>
        <messageRecipient>NCTS@BE</messageRecipient>
        <preparationDateAndTime>2024-04-05T10:30:00</preparationDateAndTime>
        <messageIdentification>msg-ncts-001</messageIdentification>
        <messageType>IE015</messageType>
        <TransitRequest>
            <HEAHEA>
                <RefNumHEA4>21BE000000001</RefNumHEA4>
                <TypeOfCustomsProc>TT</TypeOfCustomsProc>
                <!-- More fields -->
            </HEAHEA>
        </TransitRequest>
    </IE015>
    """;

// Create message
ChannelMessage message = new ChannelMessage(
    "ncts-msg-" + System.currentTimeMillis(),
    declarationXml.getBytes(StandardCharsets.UTF_8),
    Map.of(
        "Content-Type", "application/xml",
        "messageType", "IE015"
    )
);

// Send declaration
try {
    OperationResult result = channel.push(message);
    if (result.isSuccess()) {
        String correlationId = result.metadata().get("correlationId");
        System.out.println("Message sent, correlation ID: " + correlationId);
        // Store correlationId for later polling
        saveCorrrelationId(correlationId);
    }
} catch (ChannelException e) {
    System.err.println("Failed to send declaration: " + e.getMessage());
}
```

### IDMS Declaration (Import)

```java
// Similar structure for IDMS
String idmsXml = """
    <IE415>
        <MessageHeader>
            <sender>import-system@BE0987654321</sender>
            <recipient>IDMS@BE</recipient>
            <messageTimestamp>2024-04-05T10:30:00Z</messageTimestamp>
            <messageId>msg-idms-001</messageId>
            <messageType>IE415</messageType>
        </MessageHeader>
        <ImportRequest>
            <!-- IDMS specific fields -->
        </ImportRequest>
    </IE415>
    """;

ChannelMessage message = new ChannelMessage(
    "idms-msg-" + System.currentTimeMillis(),
    idmsXml.getBytes(StandardCharsets.UTF_8),
    Map.of(
        "Content-Type", "application/xml",
        "messageType", "IE415"
    )
);

OperationResult result = channel.push(message);
```

## Receiving Notifications

### Pull Mode Example (Polling)

```java
import com.flow.connect.model.PullRequest;

// Poll for notifications using correlation ID
String correlationId = "9e18c70864bf-46bf-b207-c2000198dee8";
PullRequest pullRequest = new PullRequest(correlationId, null);

try {
    PullResult result = channel.pull(pullRequest);
    
    for (ChannelMessage notification : result.messages()) {
        System.out.println("Notification ID: " + notification.messageId());
        System.out.println("Type: " + notification.messageType());
        String content = new String(notification.messageContent(), StandardCharsets.UTF_8);
        
        // Parse and process based on type
        processNotification(notification.messageType(), content);
    }
} catch (ChannelException e) {
    System.err.println("Failed to pull notifications: " + e.getMessage());
}

private void processNotification(String messageType, String content) {
    switch (messageType) {
        case "IE428", "CC528C" -> handleApprovalMessage(content);
        case "IE416", "CC329C" -> handleRefusalMessage(content);
        case "IE429", "CC529C" -> handleReleaseMessage(content);
        case "IE451", "CC351C" -> handleRiskMessage(content);
        default -> System.out.println("Unknown message type: " + messageType);
    }
}
```

### Spring Boot Callback Endpoint

```java
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/customs/callback")
public class EongwCallbackController {
    
    private final EongwChannel eongwChannel;
    private final NotificationService notificationService;
    
    @PostMapping
    public ResponseEntity<String> handleEongwCallback(
            @RequestHeader("X-signature") String signature,
            @RequestHeader("X-Message-type") String messageType,
            @RequestHeader("Correlation-id") String correlationId,
            @RequestBody String xmlContent) {
        
        System.out.println("Received callback: " + messageType);
        System.out.println("Correlation ID: " + correlationId);
        
        // Verify signature
        boolean isValid = eongwChannel.verifyCallbackSignature(
            signature,
            xmlContent.getBytes(StandardCharsets.UTF_8),
            "my-secret-key"  // Must match registered secret
        );
        
        if (!isValid) {
            System.err.println("Signature verification failed!");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid signature");
        }
        
        // Process asynchronously to keep response fast
        notificationService.processAsynchronously(
            correlationId,
            messageType,
            xmlContent
        );
        
        // Return 200 OK immediately
        return ResponseEntity.ok("Received");
    }
}
```

### Async Processing Service

```java
import org.springframework.scheduling.annotation.Async;
import java.util.concurrent.CompletableFuture;

@Service
public class NotificationService {
    
    @Async
    public void processAsynchronously(String correlationId, String messageType, String xmlContent) {
        try {
            // Parse XML
            Document doc = parseXml(xmlContent);
            
            // Route by message type
            switch (messageType) {
                case "IE428" -> handleApproval(doc, correlationId);
                case "IE416" -> handleRefusal(doc, correlationId);
                case "IE429" -> handleRelease(doc, correlationId);
                case "IE451" -> handleRiskAnalysis(doc, correlationId);
            }
            
            // Store result in database
            storeNotification(correlationId, messageType, doc);
            
        } catch (Exception e) {
            logError("Failed to process notification", e);
        }
    }
    
    private void handleApproval(Document doc, String correlationId) {
        // Get declaration from database using correlationId
        Declaration declaration = declarationRepository.findByCorrelationId(correlationId);
        
        // Update status
        declaration.setStatus("APPROVED");
        declaration.setApprovedAt(Instant.now());
        
        // Extract details from XML
        String approvalCode = extractApprovalCode(doc);
        declaration.setApprovalReference(approvalCode);
        
        declarationRepository.save(declaration);
    }
    
    private void handleRefusal(Document doc, String correlationId) {
        Declaration declaration = declarationRepository.findByCorrelationId(correlationId);
        declaration.setStatus("REFUSED");
        declaration.setRefusedAt(Instant.now());
        
        // Extract refusal reason
        String reason = extractRefusalReason(doc);
        declaration.setRefusalReason(reason);
        
        // Notify system
        notifyUserOfRefusal(declaration, reason);
        
        declarationRepository.save(declaration);
    }
}
```

## Query Operations

### Search Notifications by Criteria

```java
import com.flow.connect.model.QueryRequest;

// Query by correlation ID
QueryRequest query1 = new QueryRequest(
    "QueryByCorrelation",
    correlationId
);

QueryResult result = channel.query(query1);

// Query by LRN (Local Reference Number)
QueryRequest query2 = new QueryRequest(
    "QueryByLRN",
    localReferenceNumber
);

result = channel.query(query2);

// Process results
for (ChannelMessage msg : result.messages()) {
    System.out.println("Found: " + msg.messageType() + " - " + msg.messageId());
}
```

## Error Handling

### Handling Channel Exceptions

```java
import com.flow.connect.exception.ChannelException;

try {
    channel.connect(config);
} catch (ChannelException e) {
    if (e.getMessage().contains("credentials")) {
        System.err.println("Invalid credentials - check FODFIN registration");
    } else if (e.getMessage().contains("HTTPS")) {
        System.err.println("Callback URL must use HTTPS");
    } else if (e.getMessage().contains("network")) {
        System.err.println("Network error - check firewall rules");
    } else {
        System.err.println("Connection failed: " + e.getMessage());
    }
}
```

### Retry Logic with Exponential Backoff

```java
public class EongwRetryPolicy {
    
    public static OperationResult pushWithRetry(
            EongwChannel channel,
            ChannelMessage message,
            int maxRetries) {
        
        int retryCount = 0;
        long backoffMs = 1000; // Start with 1 second
        
        while (retryCount < maxRetries) {
            try {
                return channel.push(message);
            } catch (ChannelException e) {
                retryCount++;
                
                if (retryCount >= maxRetries) {
                    throw e;
                }
                
                System.out.println("Retry " + retryCount + " after " + backoffMs + "ms");
                
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Retry interrupted", ie);
                }
                
                // Exponential backoff: max 60 seconds
                backoffMs = Math.min(backoffMs * 2, 60000);
            }
        }
        
        throw new ChannelException("Max retries exceeded");
    }
}
```

## Configuration for Different Scenarios

### Lightweight System (Low Volume)

```java
// Use pull mode for low-frequency batch processing
EongwChannel channel = new EongwChannel(EongwEnvironment.PRODUCTION);

// Don't register callback
ChannelConfiguration config = new ChannelConfiguration(
    "EONGW",
    null,  // No callback for pull mode
    credentials,
    null,
    Map.of("channelEnvironment", "NCTS_PRODUCTION")
);

channel.connect(config);

// Periodically poll for notifications
scheduler.scheduleAtFixedRate(() -> {
    try {
        PullResult result = channel.pull(new PullRequest(correlationId, null));
        // Process...
    } catch (ChannelException e) {
        logger.error("Pull failed", e);
    }
}, 0, 5, TimeUnit.MINUTES);
```

### High-Volume System (Real-time)

```java
// Use push mode with callbacks for high throughput
EongwChannel channel = new EongwChannel(EongwEnvironment.PRODUCTION);

// Register callback for real-time notifications
channel.getCallbackUrlManager().registerCallbackUrl(
    "high-volume-system",
    "https://production.example.com/eongw/callback",
    "production-secret"
);

ChannelConfiguration config = new ChannelConfiguration(
    "EONGW",
    "https://production.example.com/eongw/callback",
    credentials,
    null,
    Map.of("channelEnvironment", "AES_PRODUCTION")
);

channel.connect(config);

// Send declarations continuously (with 3-thread limit)
ExecutorService executor = Executors.newFixedThreadPool(3);

for (Declaration decl : declarations) {
    executor.submit(() -> {
        try {
            OperationResult result = channel.push(
                new ChannelMessage(
                    decl.getId(),
                    decl.getXmlContent().getBytes(UTF_8),
                    Map.of(
                        "Content-Type", "application/xml",
                        "messageType", decl.getMessageType()
                    )
                )
            );
            String correlationId = result.metadata().get("correlationId");
            decl.setCorrelationId(correlationId);
        } catch (ChannelException e) {
            logger.error("Push failed for " + decl.getId(), e);
        }
    });
}
```

## Environment Switching

### Runtime Environment Selection

```java
@Configuration
@ConfigurationProperties("customs.eongw")
public class EongwChannelConfig {
    
    private String environment; // "ACCEPTANCE" or "PRODUCTION"
    private String channelEnvironment; // e.g. "IDMS_ACCEPTANCE", "AES_PRODUCTION"
    private String clientId;
    private String clientSecret;
    private String callbackUrl;
    
    @Bean
    public EongwChannel eongwChannel() {
        EongwEnvironment env = EongwEnvironment.valueOf(environment);
        EongwChannel channel = new EongwChannel(env);
        
        ChannelCredentials credentials = new ChannelCredentials(
            clientId,
            clientSecret,
            null
        );
        
        ChannelConfiguration config = new ChannelConfiguration(
            "EONGW",
            callbackUrl,
            credentials,
            null,
            Map.of("channelEnvironment", channelEnvironment)
        );
        
        try {
            channel.connect(config);
        } catch (ChannelException e) {
            throw new IllegalStateException("Failed to connect to EONGW", e);
        }
        
        return channel;
    }
}
```

### Application Properties

```properties
# application.properties (development)
customs.eongw.environment=ACCEPTANCE
customs.eongw.channelEnvironment=IDMS_ACCEPTANCE
customs.eongw.clientId=dev_client_id
customs.eongw.clientSecret=dev_client_secret
customs.eongw.callbackUrl=https://dev.example.com/callback

---

# application-prod.properties (production)
customs.eongw.environment=PRODUCTION
customs.eongw.channelEnvironment=IDMS_PRODUCTION
customs.eongw.clientId=${EONGW_CLIENT_ID}
customs.eongw.clientSecret=${EONGW_CLIENT_SECRET}
customs.eongw.callbackUrl=${EONGW_CALLBACK_URL}
```

## Monitoring and Logging

### Setting Up Logback

```xml
<!-- logback-spring.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/eongw.log</file>
        <encoder>
            <pattern>%d{ISO8601} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/eongw.%d{yyyyMMdd}.%i.log</fileNamePattern>
            <maxFileSize>100MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
    </appender>
    
    <logger name="com.flow.connect.eongw" level="DEBUG" additivity="false">
        <appender-ref ref="FILE" />
        <appender-ref ref="STDOUT" />
    </logger>
    
    <root level="INFO">
        <appender-ref ref="FILE" />
    </root>
</configuration>
```

### Metrics and Monitoring

```java
import org.springframework.actuate.micrometer.MeterRegistry;

@Service
public class EongwMetrics {
    
    private final MeterRegistry meterRegistry;
    private final AtomicInteger activeDeclarations = new AtomicInteger(0);
    
    public void recordDeclarationSent() {
        meterRegistry.counter("eongw.declarations.sent").increment();
        activeDeclarations.incrementAndGet();
    }
    
    public void recordDeclarationProcessed() {
        activeDeclarations.decrementAndGet();
        meterRegistry.gauge("eongw.declarations.active", activeDeclarations);
    }
    
    public void recordNotificationReceived(String type) {
        meterRegistry.counter("eongw.notifications.received", "type", type).increment();
    }
    
    public void recordError(String operation) {
        meterRegistry.counter("eongw.errors", "operation", operation).increment();
    }
}
```

---

For more information, see [README.md](README.md) and [IMPLEMENTATION_GUIDE.md](IMPLEMENTATION_GUIDE.md).
