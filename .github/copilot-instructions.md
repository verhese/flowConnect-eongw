# Workspace Instructions: FlowConnect EONGW

Guidelines for contributing to the Economic Operator Notification Gateway (EONGW) implementation.

## Code Style & Patterns

**Java Conventions**:
- Java 25+ required (targets `maven.compiler.release=25`)
- Use immutable `record` classes for all DTOs (e.g., `DeclarationRequest`, `ChannelConfiguration`)
- PascalCase for classes, camelCase for methods/fields, UPPER_SNAKE_CASE for constants
- Thread-safe state: prefer `ConcurrentHashMap` for shared mutable collections

**Logging**:
- SLF4J with Logback via `private static final Logger logger = LoggerFactory.getLogger(ClassName.class)`
- Use `logger.debug()` for flow details, `logger.info()` for significant steps, `logger.error()` for failures

**Error Handling**:
- Throw `ChannelException` (from flow-connect-api) for all operation failures
- Include root cause: `throw new ChannelException("operation failed: " + e.getMessage(), e)`
- Always validate method parameters; raise `ChannelException` for invalid inputs

**Validation Patterns** (see `CallbackUrlManager` as reference):
- Define constraints as named constants: `private static final int SYSTEM_NAME_MAX_LENGTH = 24`
- Validate before storing; raise early with descriptive message
- HTTPS enforcement, URL length limits, system name constraints are spec-mandated (Belgian customs)

## Architecture

**Five Packages**:
1. **Main** (`EongwChannel`) - `CommunicationChannel` implementation; manages connection, token refresh, operations
2. **auth/** (`FediamAuthClient`) - OAuth2 client credentials flow; caches tokens with 60-second refresh buffer
3. **callback/** (`CallbackUrlManager`) - Callback URL registration, validation (HTTPS, max 200 chars, max 24-char system names)
4. **model/** - Immutable records: `EongwEnvironment`, `DeclarationRequest`, `NotificationResponse`
5. **util/** - `SignatureVerifier` (SHA-256 callbacks), `MessageBuilder` (message construction)

**Operations** (all required by `CommunicationChannel` interface):
- **PUSH**: Send declaration, receive sync response (IE928 or IE906/IE917)
- **PULL**: Poll for async notifications (IEx28, IEx16, IEx29, IEx51)
- **QUERY**: Search by correlation ID or LRN

See [IMPLEMENTATION_GUIDE.md](IMPLEMENTATION_GUIDE.md#Architecture-Diagram) for component diagram.

## Build and Test

**Essential Commands**:
```bash
mvn clean compile       # Compile sources
mvn test               # Run 3 test classes (EongwChannelTest, SignatureVerifierTest, CallbackUrlManagerTest)
mvn clean package      # Full build (compile + test + package)
mvn verify            # Same as package (preferred for CI/CD)
mvn clean install     # Install to ~/.m2/repository for local consumers
```

`flow-connect-api` resolves from `~/.m2/repository` (run `mvn clean install` in the sibling `api` checkout after API changes) or from GitHub Packages when authenticated. CI (`.github/workflows/maven.yml`) publishes to GitHub Packages on version tag pushes (or manual dispatch with `publish`).

**Test Coverage**:
- Unit tests in `src/test/java/com/flow/connect/eongw/`
- JUnit 5 with `@DisplayName` annotations for readability
- Tests cover: connection flows, validation constraints, error handling, signature verification

**Build Properties**:
- Java 25+ (enforced)
- UTF-8 source encoding
- Compiler: Maven 3.13.0
- Surefire plugin: 3.0.0-M9 (test runner)

## Project-Specific Conventions

**OAuth2 Authentication**:
- Client Credentials flow with Belgian FEDIAM servers
- Token cached in `EongwChannel` with 60-second refresh buffer (expires ~3600 seconds)
- Two environments: ACCEPTANCE (testing) and PRODUCTION (live)
  - ACC: `https://fediam-a.minfin.be/...`
  - PROD: `https://fediam.minfin.fgov.be/...`
- Credentials obtained from Belgian customs helpdesk (see README.md Configuration section)

**Callback URL Constraints** (Belgian customs specification—not optional):
- HTTPS only (HTTP rejected in `CallbackUrlManager.registerCallbackUrl()`)
- No explicit port allowed (only default 443 via HTTPS)
- System name: max 24 characters
- URL: max 200 characters
- Signature format: `Sha256=<Base64(SHA256(secret + messageContent))>` via `SignatureVerifier`

**Performance Guidelines**:
- Max 3 threads for sending declarations (recommendation documented in README.md)
- Token caching prevents repeated FEDIAM calls
- Pull mode rate-limited to 4 requests/second per trader (HTTP 429 if exceeded)

**Message Types** (Belgian customs systems):
- **NCTS** (Transit): IE015, IE013, IE170, IE014, IE054, IE007, IE044 (requests)
- **IDMS** (Import): IE415, IE414, IE413, IE432 (requests)
- **AES** (Export/Exit): IE515, IE513, IE514, IE511 (requests)
- **Responses**: IE928 (technical acknowledge), IE906/IE917 (errors), IEx28 (approval), IEx16 (refusal), IEx29 (release), IEx51+ (risk/control)

## Critical Gotchas

1. **HTTPS Enforcement**: `CallbackUrlManager` rejects HTTP URLs. This is spec-mandated; don't add exceptions.
2. **Token Refresh**: `ensureValidAccessToken()` checks expiration; token automatically refreshes 60 seconds before expiry. Credentials must be re-supplied manually if completely expired.
3. **Signature Verification**: SHA-256 hash must include both secret AND messageContent: `SHA256(secret.getBytes() + content)`. See `SignatureVerifier.generateSignature()`.
4. **Belgian Customs Specifics**: This implementation is for the Belgian *Federal Public Service Finance* (FOD FIN) EONGW. System names must align with registered identifiers in MyMinfin portal.
5. **Testing**: Acceptance environment should be used first before Production. See `EongwEnvironment` enum.

## Documentation Map

- **README.md**: Complete feature overview, usage examples, security/performance sections
- **QUICKSTART.md**: 10-minute setup guide with minimal examples
- **EXAMPLES.md**: NCTS/IDMS/AES declarations, push/pull modes, Spring Boot integration, error handling, retry logic
- **IMPLEMENTATION_GUIDE.md**: Architecture diagrams, PDF specification mappings, extension points, deployment checklist
- **PROJECT_SUMMARY.md**: Project overview, file stats, compliance checklist

When adding new features, update relevant docs (link preferred over embedding; see workspace-instructions template principle "Link, don't embed").

## Key Dependencies

| Library | Version | Role |
|---------|---------|------|
| flow-connect-api | 0.1.1 | Channel interface contract |
| httpclient | 4.5.14 | OAuth2 and API calls |
| jackson-databind | 2.15.2 | JSON/XML serialization |
| slf4j-api / logback-classic | 2.0.7 / 1.5.32 | Structured logging |
| junit-jupiter | 5.9.2 | Unit testing framework |

## Extension Patterns

For implementing new features:

1. **New message types**: Extend `MessageBuilder` with static helper methods (pattern: `build<SystemName>MessageHeader()`)
2. **Custom authentication**: Subclass `FediamAuthClient` and override `getAccessToken()`
3. **Custom validators**: Override `validateCallbackUrl()` in `EongwChannel` or extend validation rules in `CallbackUrlManager`
4. **New operations**: Add methods to `EongwChannel`, document in `supports(ChannelOperation)`

See [IMPLEMENTATION_GUIDE.md#Extension-Points](IMPLEMENTATION_GUIDE.md) for details.

## References

- **Specification**: Message Implementation Guide - EONGW v2.0 (12/11/2024), Federal Public Service Finance Belgium
- **MyMinfin Portal**: https://eservices.minfin.fgov.be/myminfin-web
- **RMA (Roles)**: https://iamapps.belgium.be/rma/
- **FlowConnect**: Parent framework (com.flow.connect package)
