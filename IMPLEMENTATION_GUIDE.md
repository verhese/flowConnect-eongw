# EONGW Implementation Architecture

## Overview

This document describes how the FlowConnect EONGW implementation maps to the Message Implementation Guide specification (v2.0).

## Architecture Diagram

```
┌─────────────────────┐
│   Your Application  │
└──────────┬──────────┘
           │
           ▼
┌──────────────────────────────┐
│   EongwChannel               │ ◄── CommunicationChannel Interface
│  (Main implementation)        │
│  - Connection management     │
│  - Push/Pull/Query ops       │
└──────────┬───────────────────┘
           │
      ┌────┼────┐
      │    │    │
      ▼    ▼    ▼
┌─────────────────────────┐   ┌──────────────────────┐
│ FediamAuthClient        │   │ CallbackUrlManager   │
│ (OAuth2 authentication) │   │ (Callback config)    │
└─────────────────────────┘   └──────────────────────┘
           │                            │
           ▼                            ▼
    ┌──────────────┐           ┌────────────────┐
    │  FEDIAM      │           │  MyMinfin      │
    │  Auth Server │           │  Portal        │
    └──────────────┘           └────────────────┘
           │
           ▼
┌──────────────────────────────┐
│  Customs Backend Systems     │
│  - IDMS (Importers)          │
│  - NCTS (Transit)            │
│  - AES (Export/Exit)         │
└──────────────────────────────┘
           │
           ├─ Sync Response (IE928, IE906, IE917)
           │
           ▼ (via CallbackUrl or Pull)
    ┌──────────────┐
    │ EONGW API    │
    └──────────────┘
           │
           ├─ Async Responses (IEx28, IEx16, IEx29, IEx51)
           │
           ▼
    Your Callback Server (or Pull API)
```

## PDF Specification Mappings

### Section 1: Introduction

**Specification**: "EONGW is a common access point to deliver business response messages asynchronously"

**Implementation**:
- `EongwChannel.push()` - Sends declarations to customs backend
- `EongwChannel.pull()` - Polls EONGW for async responses
- `CallbackUrlManager` - Configures push (callback) mode
- `FediamAuthClient` - Handles secure communication

### Section 2: Configuration

**Get Credentials from FODFIN**:
```
Specification: Email helpdesk with organization details
Implementation: Store credentials in ChannelConfiguration
─ client_id: Provided by FODFIN
─ client_secret: Provided by FODFIN
─ scope: 'customsb2b' (hardcoded in FediamAuthClient)
```

**Setup of Callback URL**:
```
Specification: Register callback URL via MyMinfin portal
Implementation: CallbackUrlManager class
Methods:
─ registerCallbackUrl(systemName, callbackUrl, secret)
─ registerDefaultCallbackUrl(callbackUrl, secret)
─ validateCallbackUrl(config)

Constraints:
─ systemName: max 24 characters ✓
─ callbackUrl: HTTPS only, no port, max 200 chars ✓
─ secret: Used for SHA-256 signature generation ✓
```

### Section 3: Workflow

#### 3.1 Retrieving Access Token

**Specification**:
```
POST /sso/oauth2/realms/root/realms/externalws/access_token
Authorization: Basic base64(client_id:client_secret)
Content-Type: application/x-www-form-urlencoded
grant_type=client_credentials&scope=customsb2b
```

**Implementation**: `FediamAuthClient.getAccessToken()`
- Encodes credentials in Base64 ✓
- POSTs to FEDIAM endpoint ✓
- Returns token with expires_in ✓
- Used by EongwChannel with caching ✓

#### 3.2 Constructing Declaration Request

**Specification**:
```xml
<messageSender>systemName@enterpriseNumber</messageSender>
<messageRecipient>NCTS@BE | IDMS@BE | AES@BE</messageRecipient>
<preparationDateAndTime>ISO-8601</preparationDateAndTime>
<messageIdentification>unique-id</messageIdentification>
<messageType>IE415, IE515, IE015, etc.</messageType>
```

**Implementation**: `MessageBuilder` utility class
- `buildNctsMessageHeader()` ✓
- `buildIdmsMessageHeader()` ✓
- `formatNctsMessageSender()` ✓
- `validateDeclarationRequest()` ✓

#### 3.3 Synchronous & Asynchronous Responses

**Specification**:
```
Sync Response (immediate):
─ IE928: Technical achievement with correlationId
─ IE906/IE917: Technical error

Async Response (via callback/pull):
─ IEx28: Approval message
─ IEx16: Refusal message
─ IEx29: Release message
─ IEx51+: Risk & control messages
```

**Implementation**:
- `EongwChannel.push()` - Sends, receives sync response
- `EongwChannel.pull()` - Receives async responses
- `NotificationResponse` - Models async responses
- `ChannelMessage` - Generic message container

### Section 4: Endpoints

**Acceptance Environment**:
```
FEDIAM: https://fediam-a.minfin.be/sso/oauth2/realms/root/realms/externalws/access_token
Pull API: https://wsapi-a.minfin.be/EO/Notification/OAU/v1/api/v1/b2b/eoNotifications
MyMinfin: https://test-eservices.minfin.be/myminfin-web/pages/public
```

**Production Environment**:
```
FEDIAM: https://fediam.minfin.fgov.be/sso/oauth2/realms/root/realms/externalws/access_token
Pull API: https://wsapi.minfin.fgov.be/EO/Notification/OAU/v1/api/v1/b2b/eoNotifications
MyMinfin: https://eservices.minfin.fgov.be/myminfin-web/pages/public
```

**Implementation**: `EongwChannelEnvironment` enum
- Routes endpoints by system and stage (IDMS/AES/NCTS x ACCEPTANCE/PRODUCTION)
- `FediamAuthClient(environment)` constructor ✓
- `CallbackUrlManager(environment)` constructor ✓

### Section 5: Performance Concerns

#### Token Caching
**Specification**: "It is highly recommended to use the same token to submit multiple declarations"

**Implementation**:
```java
// In EongwChannel
private String accessToken;
private long tokenExpiresAt;
private void ensureValidAccessToken()  // Refreshes if needed
```

#### Thread Pool Size
**Specification**: "Use a maximum of 3 threads for sending declarations"

**Documentation**: Noted in README.md performance section

#### Queue Sizing
**Specification**: "EO systems should absorb at least twice the rate of declarations"

**Documentation**: Callback configuration guidance in README

#### Pull Mode Throttling
**Specification**: "Limit: 4 requests/second/trader, HTTP 429 if exceeded"

**Documentation**: Noted in README with error handling guidance

### Section 6: Security Concerns

#### Firewall
**Specification**: "Whitelist IP addresses: 144.125.50.213, 140.209.235.90, 193.191.216.0/25"

**Documentation**: Provided in README.md security section

#### Response Message Signature
**Specification**:
```java
// X-signature header calculation
X-signature = "Sha256=" + Base64.encode(SHA256(secret + messageContent))
```

**Implementation**: `SignatureVerifier` class
- `generateSignature(secret, messageContent)` ✓
- `verify(signatureHeader, messageContent, secret)` ✓
- `isValidSignatureFormat(signatureHeader)` ✓

```java
public String generateSignature(String secret, byte[] messageContent) {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    md.update(secret.getBytes(UTF_8));
    md.update(messageContent);
    return "Sha256=" + Base64.encode(md.digest());
}
```

#### Basic Authentication (Optional)
**Specification**: "systemName@EORI is the user, secret is the password"

**Documentation**: Callback security notes in README

### Section 7: Testing of Callback URL

**Specification**: "EONGW UI allows testing specific callback URLs"

**Documentation**: Provided in README "Verifying Callback Signatures" section

## Response Handling Flows

### Push Mode (Callback)

```
1. Call channel.push(message)
   ↓
2. Obtain access token (cached if available)
   ↓
3. POST declaration to customs backend
   ↓
4. Receive sync response (IE928 with correlationId)
   ↓
5. Return OperationResult with correlationId
   ↓
6. EONGW processes async
   ↓
7. EONGW POSTs callback to registered URL
   ↓
8. Your app receives: X-signature, X-Message-type, Correlation-id headers
   ↓
9. Verify X-signature using SignatureVerifier
   ↓
10. Process notification
```

### Pull Mode (Polling)

```
1. Call channel.pull(pullRequest)
   ↓
2. Ensure valid access token
   ↓
3. GET /eoNotifications?correlationId=X
   ↓
4. Parse JSON array of notification IDs
   ↓
5. GET /eoNotifications/{notificationId} for each
   ↓
6. Parse XML/JSON responses
   ↓
7. Return PullResult with all messages
   ↓
8. Your app processes notifications
```

## Extension Points

### Adding New Message Types

```java
// Extend MessageBuilder
public static String buildCustomMessageHeader(DeclarationRequest req) {
    // Custom format for new backend system
}
```

### Adding Custom Validators

```java
// Extend EongwChannel
protected void validateCallbackUrl(ChannelConfiguration config) {
    super.validateCallbackUrl(config);
    // Additional validation
}
```

### Custom Authentication

```java
// Extend FediamAuthClient
public class CustomAuthClient extends FediamAuthClient {
    @Override
    public String getAccessToken(String clientId, String clientSecret) {
        // Custom logic
    }
}
```

## Testing Strategy

### Unit Tests (Included)

1. **EongwChannelTest**
   - Connection flow
   - Operation support
   - Error handling

2. **SignatureVerifierTest**
   - Signature generation
   - Signature verification
   - Format validation

3. **CallbackUrlManagerTest**
   - URL registration validation
   - System name constraints
   - Protocol enforcement

### Integration Tests (Recommended)

```java
@Test
public void testFullDeclarationWorkflow() {
    // 1. Connect
    // 2. Send declaration
    // 3. Verify sync response
    // 4. Poll for async response
    // 5. Verify callback (if enabled)
}
```

### Manual Testing

Use the EONGW UI "NOTIFICATIONS" tab to:
- Search notifications by LRN, correlationId, notificationId
- View message content
- Resend messages
- Verify callback response

## Deployment Checklist

- [ ] Register with customs helpdesk
- [ ] Obtain client_id and client_secret
- [ ] Configure callback HTTPS endpoint
- [ ] Register callback URL in MyMinfin
- [ ] Whitelist SPF IP addresses in firewall
- [ ] Test token generation
- [ ] Test declaration submission
- [ ] Test callback signature verification
- [ ] Implement proper error handling
- [ ] Configure thread pool (max 3)
- [ ] Set up monitoring/logging
- [ ] Test with acceptance environment first
- [ ] Switch to production with verified config

## References

- **PDF**: Message Implementation Guide - EONGW v2.0
- **MyMinfin**: https://eservices.minfin.fgov.be/myminfin-web
- **RMA**: https://iamapps.belgium.be/rma/
- **FlowConnect**: Parent framework for communication channels
