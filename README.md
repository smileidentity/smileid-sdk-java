# Smile ID Java SDK

[![Maven Central](https://img.shields.io/maven-central/v/com.smileidentity/usesmileid-java?label=Maven%20Central)](https://central.sonatype.com/artifact/com.smileidentity/usesmileid-java)
[![CI](https://img.shields.io/github/actions/workflow/status/smileidentity/smileid-sdk-java/test.yml?branch=main&label=CI)](https://github.com/smileidentity/smileid-sdk-java/actions/workflows/test.yml)
[![License](https://img.shields.io/github/license/smileidentity/smileid-sdk-java)](LICENSE)

Official Smile ID server-side SDK for Java — V3 APIs.

This repository is under active development. Releases follow semantic versioning, so breaking changes only ship in a new major version.

- Group: `com.smileidentity`
- Artifact: `usesmileid-java`
- Requires Java 11 or later

## Install

The SDK is published to Maven Central as `com.smileidentity:usesmileid-java`.

Gradle:

```kotlin
implementation("com.smileidentity:usesmileid-java:13.6.0")
```

Maven:

```xml
<dependency>
  <groupId>com.smileidentity</groupId>
  <artifactId>usesmileid-java</artifactId>
  <version>13.6.0</version>
</dependency>
```

## Create a client

Construct one `SmileID` client with your partner id and API key. The SDK manages authentication for you: before each request it fetches a short-lived token from the Smile ID API. A verification job's token is bound to that job's product and, when the job names one, its user; other calls get a token with neither. You never handle tokens yourself.

```java
import com.smileidentity.client.Environment;
import com.smileidentity.client.SmileID;

SmileID smile = SmileID.builder()
    .partnerId("1234")
    .apiKey(System.getenv("SMILE_API_KEY"))
    .environment(Environment.SANDBOX)
    .defaultCallbackUrl("https://app.example.com/callback")
    .build();
```

Configuration options:

| Option | Default | Notes |
|---|---|---|
| `partnerId` | required | Numeric string, no leading zeros |
| `apiKey` | required | Partner API key |
| `environment` | `SANDBOX` | `SANDBOX` or `PRODUCTION` |
| `defaultCallbackUrl` | unset | Used when a call omits `callbackUrl`; must be https |
| `baseUrl` | derived | Explicit override; wins over `environment`; must be https |
| `timeout` | 30 seconds | Per-request total timeout |
| `maxRetries` | 2 | Idempotent operations only |
| `httpClient` | SDK default | Inject your own `OkHttpClient` |

Partner ids are displayed zero-padded in the portal (for example 002) but must be passed without the leading zeros (`"2"`).

`environment` only names the sandbox and production. To reach any other Smile ID host — a development API, for instance — set `baseUrl`, which wins over `environment`:

```java
SmileID smile = SmileID.builder()
    .partnerId("2")
    .apiKey(System.getenv("SMILE_API_KEY"))
    .baseUrl("https://your-environment.example.com")
    .build();
```

The SDK only talks https. `baseUrl` must be an absolute https URL with no query or fragment — the builder rejects anything else and there is no insecure override. Callback URLs (`defaultCallbackUrl` and per-request `callbackUrl` values) must be https too: the default is checked when you build the client, per-request values are checked before any request is sent.

## Environments

The client targets the sandbox by default. Select production explicitly:

- `Environment.SANDBOX` → `https://testapi.smileidentity.com`
- `Environment.PRODUCTION` → `https://api.smileidentity.com`

## Shared models

Most verification calls need end-user details and consent:

```java
import com.smileidentity.generated.models.Consent;
import com.smileidentity.generated.models.UserDetails;
import java.time.Instant;

UserDetails user = UserDetails.builder()
    .givenNames("Amina Fatou")
    .lastName("Clearwater")
    .email("amina.clearwater@example.com")   // at least one of email or phoneNumber is required
    .build();

Consent consent = Consent.granted(Instant.now(), "EN", "https://example.com/privacy");
```

Non-production environments match test identities on given names, last name and email. The identity above is a recognised test identity and resolves to `clear`; an unrecognised one resolves to `block`.

Binary inputs (selfies, liveness frames, documents) accept a `File`, a `byte[]` or an `InputStream` via `BinaryInput.of(...)`, with optional `.withFilename(...)` and `.withContentType(...)`.

## Operations

### Enhanced KYC

```java
import com.smileidentity.generated.models.AcceptedResponse;
import com.smileidentity.generated.models.EnhancedKycParams;

AcceptedResponse accepted = smile.enhancedKyc().verify(EnhancedKycParams.builder()
    .country("NG").idType("NIN").idNumber("12345678901")
    .userDetails(user)
    .consent(consent)
    .userId("user_01h8x9y2z3a4b5c6d7e8f9g0h1")
    .build());
accepted.getJobId();     // "job_..."
accepted.isAccepted();   // true — normalizes "Accepted" and "accepted"
```

`verify` queues the check and delivers the result to your callback URL. `verifySync` takes the same params and returns the result directly. The result is the same payload the callback would have carried:

```java
import com.smileidentity.generated.models.EnhancedKycResult;

EnhancedKycResult result = smile.enhancedKyc().verifySync(EnhancedKycParams.builder()
    .country("NG").idType("NIN").idNumber("12345678901")
    .userDetails(user)
    .consent(consent)
    .build());
result.getJobId();                 // "job_...", from the SmileID-Job-ID header
result.getUserId();                // "user_...", from the User-ID header
result.getStatus();                // "clear", "attention", "block" or "error"
result.getReason();                // e.g. "medium_risk"; null when clear
result.getIdFields();              // what the ID authority returned; null on block and error
result.getUserProvidedInfo();      // the details you submitted, echoed back
result.getAdditionalProperties();  // any field the spec does not define
result.getResponseSignature();     // the Response-Signature header
result.getResponseTimestamp();     // the Response-Timestamp header
```

The job ID and user ID come from the response headers, or from the body when a header is missing. The response carries the same `Response-Signature` and `Response-Timestamp` headers as a webhook. The result returns them as strings (null when absent) so you can check them with your own webhook verification code. The SDK does not verify them.

If a sync check cannot be completed, `verifySync` throws `ApiException` (408, 424 or 500). Don't resubmit automatically: the job may still have run, and resubmitting runs and bills a second lookup.

- On a 408 or 424, the job is recorded. Read its outcome with `smile.verifications().retrieve(e.getJobId())`.
- On a 500 with a job ID, do the same. If `e.getJobId()` is null, the job wasn't created.

```java
import com.smileidentity.errors.ApiException;
import com.smileidentity.generated.models.JobStatus;

try {
  EnhancedKycResult result = smile.enhancedKyc().verifySync(params);
} catch (ApiException e) {
  int code = e.getStatusCode();
  if ((code == 408 || code == 424 || code == 500) && e.getJobId() != null) {
    JobStatus status = smile.verifications().retrieve(e.getJobId());
  }
}
```

`verifySync` never sends the client's `defaultCallbackUrl`, because the sync endpoint ignores `callback_url`. It sends a `callbackUrl` only if you set one on the params.

### Basic KYC

Basic KYC reports whether the details you submit match the ID authority's record. It never returns the record. `verify` queues the check and delivers the result to your callback URL. `verifySync` returns the result directly:

```java
import com.smileidentity.generated.models.BasicKycParams;
import com.smileidentity.generated.models.BasicKycResult;

BasicKycResult result = smile.basicKyc().verifySync(BasicKycParams.builder()
    .country("NG").idType("NIN").idNumber("12345678901")
    .userDetails(user)
    .consent(consent)
    .build());
result.getJobId();                            // "job_...", from the SmileID-Job-ID header
result.getStatus();                           // "clear", "attention", "block" or "error"
result.getMatchResults().getOverall();        // e.g. "exact_match"
result.getUserId();                           // from the User-ID header, or null
result.getResponseSignature();                // from the Response-Signature header, or null
result.getResponseTimestamp();                // from the Response-Timestamp header, or null
```

The signature is the same one a webhook carries, so you can check it with your own webhook verification code. The SDK doesn't verify it. `smile.aml().oneTimeSync(...)` returns the same three getters.

If a sync check cannot be completed, `verifySync` throws `ApiException` (408, 424 or 500). Don't resubmit automatically: the job may still have run, and resubmitting runs and bills a second lookup.

- On a 408 or 424, the job is recorded. Read its outcome with `smile.verifications().retrieve(e.getJobId())`.
- On a 500 with a job ID, do the same. If `e.getJobId()` is null, the job wasn't created.

```java
import com.smileidentity.errors.ApiException;
import com.smileidentity.generated.models.JobStatus;

try {
  BasicKycResult result = smile.basicKyc().verifySync(params);
} catch (ApiException e) {
  int code = e.getStatusCode();
  if ((code == 408 || code == 424 || code == 500) && e.getJobId() != null) {
    JobStatus status = smile.verifications().retrieve(e.getJobId());
  }
}
```

`verifySync` never sends the client's `defaultCallbackUrl`, because the sync endpoint ignores `callback_url`. It sends a `callbackUrl` only if you set one on the params.

### Document verification

```java
import com.smileidentity.generated.models.DocumentVerificationParams;
import com.smileidentity.helpers.BinaryInput;
import java.io.File;
import java.util.Arrays;
import java.util.List;

List<BinaryInput> livenessFrames = Arrays.asList(
    BinaryInput.of(new File("live1.jpg")),
    BinaryInput.of(new File("live2.jpg")),
    BinaryInput.of(new File("live3.jpg")),
    BinaryInput.of(new File("live4.jpg")),
    BinaryInput.of(new File("live5.jpg")),
    BinaryInput.of(new File("live6.jpg")));   // 6 to 8 frames

AcceptedResponse accepted = smile.documents().verify(DocumentVerificationParams.builder()
    .selfieImage(BinaryInput.of(new File("selfie.jpg")))
    .livenessImages(livenessFrames)
    .document(BinaryInput.of(new File("doc.jpg")))
    .country("NG")                             // idType optional: auto-classified
    .userDetails(user)
    .consent(consent)
    .build());
```

### AML screening

```java
import com.smileidentity.generated.models.OneTimeAmlCallback;
import com.smileidentity.generated.models.OneTimeAmlParams;

OneTimeAmlCallback result = smile.aml().oneTimeSync(
    OneTimeAmlParams.builder()
        .countries(Arrays.asList("NG", "KE"))
        .fullName("John Doe")
        .userDetails(UserDetails.builder()
            .givenNames("John").lastName("Doe").email("john@example.com").build())
        .consent(Consent.granted("2026-03-06T12:00:00.000Z", "EN", "https://example.com/privacy"))
        .build());
```

`result.getJobId()` returns the job ID from the `SmileID-Job-ID` response header.

If the screening cannot be completed, `oneTimeSync` throws `ApiException`:

- On a 408, the provider did not answer in time. Nothing was billed and the job is final in `error`, so reading its status only returns that error. Resubmit the screening instead. Pass an idempotency key with `oneTimeSync(params, idempotencyKey, options)` to make the resubmission safe to repeat; with a key, the SDK also retries a 408 for you.
- On a 500 with a job ID, read the outcome with `smile.verifications().retrieve(e.getJobId())`. If `e.getJobId()` is null, the job wasn't created.

`smile.aml().oneTime(params)` queues the same screening and delivers the result to your callback URL. `smile.aml().monitoring(params)` enrols the entity for ongoing monitoring, and `smile.aml().monitoringNews(jobId, reference, params)` reads its news media.

### Address verification

`address().verify` queues an address verification and delivers the result to your callback URL. Nigeria needs `utilityNumber`, `utilityProvider` and `utilityType`; South Africa needs `idNumber`:

```java
import com.smileidentity.generated.models.AddressAcceptedResponse;
import com.smileidentity.generated.models.AddressVerificationParams;

AddressAcceptedResponse accepted = smile.address().verify(AddressVerificationParams.builder()
    .address("12 Test Road, Testville").country("NG")
    .utilityNumber("0123456789").utilityProvider("IKEDC").utilityType("PrePaid")
    .userDetails(user)
    .consent(consent)
    .build());
accepted.getJobId();
```

### Phone number verification

`phone().verify` queues a check of a phone number against its registration. Kenya needs `idNumber` and Ghana needs `operator`:

```java
import com.smileidentity.generated.models.PhoneVerificationParams;

AcceptedResponse accepted = smile.phone().verify(PhoneVerificationParams.builder()
    .country("GH").phoneNumber("+233241234567").operator("MTN")
    .userDetails(user)
    .consent(consent)
    .build());
```

### Smile Links

`smileLinks()` creates and manages links you hand to end users. `get`, `list` and `update` are retried like other retryable operations; a repeated update sends nothing and bills nothing. `create` is never retried.

```java
import com.smileidentity.generated.models.SmileLinkCreateParams;
import com.smileidentity.generated.models.SmileLinkIdType;
import com.smileidentity.generated.models.SmileLinkListParams;
import com.smileidentity.generated.models.SmileLinkUpdateParams;
import java.util.Collections;

SmileLinkCreated created = smile.smileLinks().create(SmileLinkCreateParams.builder()
    .idTypes(Collections.singletonList(new SmileLinkIdType("NG", "NIN", "enhanced_kyc")))
    .name("Onboarding")
    .noticePrivacyPolicyUrl("https://partner.example/privacy")
    .isSingleUse(false)
    .build());
created.getLink();                  // the URL to give the end user
smile.smileLinks().get(created.getRefId());
smile.smileLinks().update(created.getRefId(), SmileLinkUpdateParams.builder().isDisabled(true).build());
smile.smileLinks().list(SmileLinkListParams.builder().limit(20).page(1).singleUse(false).build());
```

`create` sends the client's `defaultCallbackUrl` when the params set no `callbackUrl`.

### Enhanced document verification

Same shape as document verification, but `idType` is required:

```java
import com.smileidentity.generated.models.EnhancedDocumentVerificationParams;

AcceptedResponse accepted = smile.documents().verifyEnhanced(
    EnhancedDocumentVerificationParams.builder()
        .selfieImage(BinaryInput.of(new File("selfie.jpg")))
        .livenessImages(livenessFrames)
        .document(BinaryInput.of(new File("doc.jpg")))
        .country("NG").idType("PASSPORT")
        .userDetails(user)
        .consent(consent)
        .build());
```

### Residency document verification

Passport plus the visa endorsed in it. `visa` is required. `idType` is optional and defaults to `PASSPORT`; any other value throws `ValidationException` before the request is sent. Results take longer than document verification, so rely on the callback. The callback adds an `additional_documents` array with the fields read from the visa.

```java
import com.smileidentity.generated.models.ResidencyDocumentVerificationParams;

AcceptedResponse accepted = smile.documents().verifyResidency(
    ResidencyDocumentVerificationParams.builder()
        .selfieImage(BinaryInput.of(new File("selfie.jpg")))
        .livenessImages(livenessFrames)
        .document(BinaryInput.of(new File("passport.jpg")))
        .visa(BinaryInput.of(new File("visa.jpg")))
        .country("ZA")                             // idType defaults to PASSPORT
        .userDetails(user)
        .consent(consent)
        .build());
```

#### Compare a document with the enrolled selfie

To compare the document with a user's enrolled selfie instead of a fresh capture, call `verifyWithEnrolledImage`, `verifyEnhancedWithEnrolledImage` or `verifyResidencyWithEnrolledImage` on `smile.documents()` with the enrolled `userId` set on the params. Without a `userId`, `ValidationException` is thrown before anything is sent. The SDK does not send `selfieImage`, because the API ignores it. `livenessImages` may be omitted, or sent to be checked against the enrolled selfie. If the user has no enrolled selfie, the job ends with status `error`.

```java
AcceptedResponse accepted = smile.documents().verifyWithEnrolledImage(
    DocumentVerificationParams.builder()
        .userId("user-42")
        .document(BinaryInput.of(new File("document.jpg")))
        .country("NG")
        .userDetails(user)
        .consent(consent)
        .build());
```

### Biometric KYC

```java
import com.smileidentity.generated.models.BiometricKycParams;

AcceptedResponse accepted = smile.biometricKyc().verify(BiometricKycParams.builder()
    .selfieImage(BinaryInput.of(new File("selfie.jpg")))
    .livenessImages(livenessFrames)
    .country("NG").idType("NIN").idNumber("12345678901")
    .userDetails(user)
    .consent(consent)
    .build());
```

To verify against a user's enrolled selfie instead of a fresh capture, call `verifyWithEnrolledImage(params)` with the enrolled `userId` set on the params; the selfie and liveness images may then be omitted. `userId` is required in this mode, otherwise `ValidationException` is thrown before the request is sent.

```java
AcceptedResponse accepted = smile.biometricKyc().verifyWithEnrolledImage(BiometricKycParams.builder()
    .userId("user-42")
    .country("NG").idType("NIN").idNumber("12345678901")
    .userDetails(user)
    .consent(consent)
    .build());
```

### Biometric enrollment

```java
import com.smileidentity.generated.models.EnrollParams;

AcceptedResponse accepted = smile.biometric().enroll(EnrollParams.builder()
    .selfieImage(BinaryInput.of(new File("selfie.jpg")))
    .livenessImages(livenessFrames)
    .userDetails(user)
    .consent(consent)
    .userId("user-42")
    .build());
```

To let a passing job replace the selfie of a user who is already enrolled, set `allowNewEnroll(true)` and pass that user's `userId`. `biometric().compare` takes the same option. The SDK sends it on the token request, the only place the API accepts it. Without a `userId`, or if both this and the enrolled-image grant would apply, `ValidationException` is thrown before anything is sent.

### Biometric authentication

`userId` is required and must match an enrolled user. Selfie and liveness images are required.

```java
import com.smileidentity.generated.models.AuthenticationParams;

AcceptedResponse accepted = smile.biometric().authenticate(AuthenticationParams.builder()
    .userId("user-42")
    .selfieImage(BinaryInput.of(new File("selfie.jpg")))
    .livenessImages(livenessFrames)
    .userDetails(user)
    .consent(consent)
    .build());
```

### Selfie compare

```java
import com.smileidentity.generated.models.CompareParams;
import com.smileidentity.generated.models.ComparisonImageType;

AcceptedResponse accepted = smile.biometric().compare(CompareParams.builder()
    .selfieImage(BinaryInput.of(new File("selfie.jpg")))
    .comparisonImage(BinaryInput.of(new File("id_photo.jpg")))
    .comparisonImageType(ComparisonImageType.ID_PHOTO)
    .userDetails(user)
    .consent(consent)
    .build());
```

### Job status

```java
import com.smileidentity.generated.models.JobStatus;

JobStatus status = smile.verifications().retrieve("job_01h2xcejqtf2nbrexx3vqjhp41");
status.isComplete();    // reached a decision
status.isProcessing();  // still running
status.isNotFound();    // a 404 returns this status instead of raising
status.getStatus();     // "processing", or the decision: "clear", "block", "attention", "error"
status.getCreatedAt();  // when the API generated this response, e.g. "2026-07-07T12:34:56.000Z"
```

While a job runs, `status` is `processing`. When it finishes, `status` carries the decision itself and `message` is a plain sentence such as `Job completed`. There is no literal `complete` status — read the decision from `status`, not from `message`. `isComplete()` is true for any status other than `processing` and `not_found`.

### Wait for completion

```java
import com.smileidentity.helpers.WaitOptions;
import java.time.Duration;

JobStatus done = smile.verifications().waitUntilComplete(
    accepted.getJobId(),
    WaitOptions.builder()
        .interval(Duration.ofSeconds(2))
        .timeout(Duration.ofSeconds(120))
        .treatNotFoundAsPending(true)
        .build());

done.getStatus();  // "clear", "block", "attention" or "error"
```

Polls while the job is `processing` and returns as soon as it reaches a decision. Raises `com.smileidentity.errors.TimeoutException` if the deadline passes.

### Replay a callback

```java
import com.smileidentity.generated.models.ReplayCallbackResponse;
import com.smileidentity.generated.models.ReplayParams;

ReplayCallbackResponse replayed = smile.verifications().replay(
    "job_01h2xcejqtf2nbrexx3vqjhp41",
    ReplayParams.builder().callbackUrl("https://app.example.com/callback").build());
```

A 409 means the verification is still processing; it raises `ConflictException` and is never retried automatically.

### Report user fraud

```java
import com.smileidentity.generated.models.FraudReason;
import com.smileidentity.generated.models.ReportFraudParams;

smile.users().reportFraud("user-42", ReportFraudParams.builder()
    .isFraud(true)
    .reason(FraudReason.ACCOUNT_TAKEOVER)
    .notes("Suspicious takeover pattern")
    .reportedBy("fraud-team@example.com")
    .build());

// Convenience wrappers:
smile.users().flagFraud("user-42", FraudReason.DOCUMENT_FORGERY, null, "fraud-team@example.com");
smile.users().clearFraud("user-42", "False positive after review", "fraud-team@example.com");
```

### Services

```java
import com.smileidentity.generated.models.SupportedDocumentsParams;

// No authentication needed for these three:
smile.services().bankCodes("NG");
smile.services().supportedIdTypes("NG");
smile.services().supportedDocuments(SupportedDocumentsParams.builder()
    .continent("AFRICA").countryCode("NG").locale("en-GB").build());

// Token required:
smile.services().idStatus("NG", "NIN");

// Sandbox only: fake the provider's state to test how your flow handles it.
// One of online (the default), interruption, offline or no_data (a 400 error).
smile.services().idStatus("NG", "NIN", "offline", RequestOptions.none());

// Clear the rate limit block on one ID number (token without a product):
RateLimitResetResponse reset = smile.services().resetIdNumberRateLimit(
    RateLimitResetParams.builder()
        .country("NG").idType("BVN").idNumber("00000000000").build());
```

## Error handling

All errors extend `com.smileidentity.errors.SmileIDException` and expose `getStatusCode()`, `getStatus()`, `getMessage()`, `getCode()`, `getRequestId()`, `getJobId()` and `getRawBody()`. `getJobId()` is the `SmileID-Job-ID` response header, or null when the response had none.

| Class | When |
|---|---|
| `InvalidRequestException` | HTTP 400, 415 |
| `ValidationException` | Client-side validation, raised before sending |
| `AuthenticationException` | HTTP 401 |
| `PaymentRequiredException` | HTTP 402: insufficient wallet balance |
| `PermissionException` | HTTP 403 |
| `NotFoundException` | HTTP 404 (never from `verifications().retrieve`) |
| `ConflictException` | HTTP 409: never auto-retried |
| `PayloadTooLargeException` | HTTP 413 |
| `RateLimitException` | HTTP 429 |
| `ApiException` | HTTP 5xx, and any other status without its own class, such as 408 and 424 from the sync endpoints |
| `UnexpectedResponseException` | A 2xx response body that is not a JSON object |
| `ConnectionException` | Network failure or timeout, no HTTP response |
| `TimeoutException` | `waitUntilComplete` deadline passed |

```java
import com.smileidentity.errors.PaymentRequiredException;
import com.smileidentity.errors.SmileIDException;

try {
  smile.enhancedKyc().verify(params);
} catch (PaymentRequiredException e) {
  // top up the wallet
} catch (SmileIDException e) {
  System.err.println(e.getStatusCode() + ": " + e.getMessage());
}
```

Retries: idempotent operations (status, services and Smile Link reads, Smile Link updates, plus the internal token fetch) are retried automatically on connection errors and HTTP 408, 429 and 5xx, with exponential backoff and support for `Retry-After`. Job-creating POSTs are never retried automatically — a connection failure surfaces as `ConnectionException` and the caller decides.

## Telemetry

Every request carries `SmileID-Source-SDK: java`, `SmileID-Source-SDK-Version` and a `User-Agent` string identifying the SDK and Java runtime versions. These headers are observability metadata only; they are never used for authentication.

## Contributing

See [AGENTS.md](AGENTS.md) for how the codebase is laid out and how to run the test suite.

## Security

See [SECURITY.md](SECURITY.md) for how to report a vulnerability.

## License

Licensed under the [MIT License](LICENSE).
