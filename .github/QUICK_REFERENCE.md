# EONGW Development Quick Reference

## 🚀 Getting Started

```bash
# Clone/navigate to workspace
cd c:\sysdata\flowConnect-eongw

# Build and test
mvn clean package
mvn test

# View documentation
README.md                    # Full feature guide
QUICKSTART.md               # 10-minute setup
EXAMPLES.md                 # Code examples
IMPLEMENTATION_GUIDE.md     # Architecture
```

## 📋 AI Agent Customizations Available

### Workspace Guidelines (Auto-loaded)
- `.github/copilot-instructions.md` - All conventions, build steps, gotchas

### File-Specific Guidelines (Auto-loaded)
- Edit `EongwChannel.java` → Gets connection lifecycle, token patterns, operations guide

### On-Demand Prompts (Type `/` in chat)

| Prompt | Use When | Command |
|--------|----------|---------|
| test-eongw | Running tests | `/test-eongw all` |
| add-message-type | Adding customs message support | `/add-message-type CC015C NCTS` |
| add-validator | Adding validation rules | `/add-validator callback-url` |
| implement-operation | New channel operation | `/implement-operation BATCH_PUSH` |

Full guide: [.github/CUSTOMIZATIONS.md](./.github/CUSTOMIZATIONS.md)

---

## 🏗️ Project Structure

```
src/main/java/com/flow/connect/eongw/
├── EongwChannel.java              Main channel implementation
├── auth/FediamAuthClient.java     OAuth2 authentication
├── callback/CallbackUrlManager.java  Callback registration
├── model/                         Data records
│   ├── EongwEnvironment.java
│   ├── DeclarationRequest.java
│   └── NotificationResponse.java
└── util/                          Helpers
    ├── SignatureVerifier.java      SHA-256 signatures
    └── MessageBuilder.java         Message construction

src/test/java/com/flow/connect/eongw/
├── EongwChannelTest.java
├── SignatureVerifierTest.java
└── CallbackUrlManagerTest.java
```

---

## 🔑 Key Patterns

### Connection with Token Caching
```java
// Create channel
EongwChannel channel = new EongwChannel(EongwEnvironment.PRODUCTION);

// Connect (obtains token)
channel.connect(config);

// Token auto-refreshes 60s before expiry
channel.push(message);  // Uses cached token
```

### Sending Declarations (Push Mode)
```java
ChannelMessage message = new ChannelMessage(id, type, xml, "application/xml");
OperationResult result = channel.push(message);
String correlationId = result.metadata().get("correlationId");
```

### Receiving Notifications (Pull Mode)
```java
PullRequest request = new PullRequest(correlationId, null);
PullResult result = channel.pull(request);
for (ChannelMessage msg : result.messages()) {
    // Process notification
}
```

### Callback Signature Verification
```java
boolean valid = channel.verifyCallbackSignature(
    xSignatureHeader, 
    messageBytes, 
    sharedSecret
);
```

---

## ⚠️ Critical Gotchas

| Gotcha | Solution |
|--------|----------|
| HTTPS enforcement | Always use HTTPS for callbacks, never HTTP |
| System name > 24 chars | Limited to 24 chars per `CallbackUrlManager` |
| URL > 200 chars | Limited to 200 chars per Belgian spec |
| Token expiry | Auto-refreshes 60s before expiry (in `ensureValidAccessToken()`) |
| No explicit ports | Only default HTTPS port 443 allowed (no :8443) |
| Signature mismatch | SHA-256(secret + messageContent), not just SHA-256(content) |

---

## 📚 Code Conventions

- **Java 25+** required (records, pattern matching)
- **Immutable records** for all DTOs
- **Error handling**: Throw `ChannelException` with root cause
- **Logging**: SLF4J with `logger.debug()`, `logger.info()`, `logger.error()`
- **Thread-safe**: Use `ConcurrentHashMap` for shared mutable state
- **Tests**: JUnit 5 with `@DisplayName` annotations

---

## 🧪 Testing Commands

```bash
# All tests
mvn test

# Specific test class
mvn test -Dtest=EongwChannelTest

# Specific test method
mvn test -Dtest=EongwChannelTest#testChannelId

# With code coverage
mvn clean test jacoco:report

# Full verification (compile + test + package)
mvn clean verify
```

---

## 📖 Documentation Files

| File | Purpose |
|------|---------|
| README.md | Complete guide, features, security, performance |
| QUICKSTART.md | 10-minute setup with basic examples |
| EXAMPLES.md | OAuth2, declarations, callbacks, Spring Boot integration |
| IMPLEMENTATION_GUIDE.md | Architecture, spec mappings, deployment checklist |
| PROJECT_SUMMARY.md | Project stats, structure, compliance |

---

## 🔌 Key Technologies

| Tech | Version | Purpose |
|------|---------|---------|
| Java | 25+ | Language |
| Maven | 3.6+ | Build tool |
| JUnit 5 | 5.9.2 | Testing |
| Jackson | 2.15.2 | JSON/XML |
| HttpClient | 4.5.14 | OAuth2 & API calls |
| SLF4J + Logback | 2.0.7 / 1.5.32 | Logging |

---

## 🌍 Environments

| Env | Endpoints | Use |
|-----|-----------|-----|
| ACCEPTANCE | fediam-a.minfin.be, wsapi-a.minfin.be | Testing |
| PRODUCTION | fediam.minfin.fgov.be, wsapi.minfin.fgov.be | Live |

---

## 📞 Common Questions

**Q: How do I add a new message type?**  
A: Use `/add-message-type` prompt or follow `EXAMPLES.md`

**Q: What's the token caching strategy?**  
A: 60-second refresh buffer; see `EongwChannel.instructions.md` or file itself

**Q: How do I handle callback validation?**  
A: Use `SignatureVerifier` or `CallbackUrlManager` depending on your needs

**Q: What's the max message size?**  
A: Not enforced in current implementation; Belgian spec doesn't specify

**Q: Can I use pull mode in production?**  
A: Yes, but with 4 req/sec throttling; push mode recommended for high load

---

## 🚨 Before Committing

- [ ] Run `mvn test` and all pass
- [ ] Updated relevant `.md` docs
- [ ] Followed code conventions (immutable records, `ChannelException`)
- [ ] Added test cases for new logic
- [ ] Logged significant operations (`logger.info()`)

---

## 📞 Support

- **Technical**: Check `.github/copilot-instructions.md` or file-specific instructions
- **Examples**: See `EXAMPLES.md` for usage patterns
- **Architecture**: Read `IMPLEMENTATION_GUIDE.md` for design decisions
- **Tests**: Run `/test-eongw` prompt for test guidance

---

**Pro Tip**: If working in VS Code, your customizations are automatically loaded! Type `/` to see available prompts.
