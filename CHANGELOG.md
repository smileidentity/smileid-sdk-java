# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [13.7.0] - 2026-12-18

### Added

* `JobStatus.getCreatedAt()`, from the `created_at` field that `GET /v3/status/{job_id}` always returns: when the API generated the status response.
* `services().idStatus(country, idType, sandboxStatus, options)` takes an optional `sandbox_status` query parameter, for sandbox only. It fakes the provider's state: `online` (the default), `interruption`, `offline` or `no_data` (a 400 no-data error). Production ignores it but still rejects a value not on that list. Null sends nothing.
* `deviceDetails(List<DeviceDetailEntry>)` on the params of every operation that takes `metadata` (Phone, Address, AML, AML monitoring, Basic KYC, Enhanced KYC, registration, authentication, compare, Biometric KYC, and the three document operations), sent as the `device_details` part, matching API spec v3.1303.0. Use the new `DeviceDetailEntry` with the name `ip` to give the end user's IP address when you call the API from your server. Send either `deviceDetails` or `metadata`, not both.
* `EnhancedKycResult.getDeviceSignals()` returns the `device_signals` of the Enhanced KYC result, including `device_details` with the IP address and where it was. It is no longer in `getAdditionalProperties()`.

### Changed

* `allowNewEnroll(true)` on `biometric().enroll` and `biometric().compare` now takes effect: a passing job replaces the enrolled user's selfie. Until now the SDK sent it in the job body, where the API discards it, so check any call that passes it before you upgrade. It is a token grant, so the SDK now sends it on the `POST /v3/token` request, as it does `use_enrolled_image`. It needs `userId`, which the SDK binds into the same token, and throws `ValidationException` before any request without one. `ApiRequest.Builder.allowNewEnroll(boolean)` carries the grant; a token request with both this and `use_enrolled_image` throws `ValidationException` too.

## [13.6.0] - 2026-12-09

### Added

* `EnhancedKycResult` now has typed getters for the rest of the spec's result: `getCreatedAt()`, `getCompletedAt()`, `getProduct()`, `getPartnerParams()`, `getIdFields()` (the new `EnhancedKycIdFields`, with `EnhancedKycAddress`), `getUserProvidedInfo()` (`EnhancedKycUserProvidedInfo`), `getConsent()` and `getAntifraud()`, matching API spec v3.1271.0. `product` and `partner_params` are no longer in `getAdditionalProperties()`; read them from the new getters.
* `ResidencyDocumentVerificationParams.userId` is now sent as the `user_id` body field.

### Changed

* The `userId` of Biometric KYC, registration, document, enhanced document, residency document and Enhanced KYC requests is now sent as the `user_id` body field instead of the `User-ID` header, and the `SmileID-Partner-ID` header is no longer sent on Biometric KYC and the document operations, because API spec v3.1271.0 no longer defines either header. The job's token still carries the same user and product.

## [13.5.0] - 2026-12-08

### Added

* `documents().verifyWithEnrolledImage(params)`, `documents().verifyEnhancedWithEnrolledImage(params)` and `documents().verifyResidencyWithEnrolledImage(params)`, each also with a `RequestOptions` overload, matching API spec v3.1254.0. The document is compared against the user's enrolled selfie: the `use_enrolled_image` grant and the `userId` go on the job's token request, `selfieImage` is not sent, and `livenessImages` may be omitted or sent to be checked against the enrolled selfie. `userId` is required, as for `biometricKyc().verifyWithEnrolledImage`.
* `DocumentOperations.documentVerificationRequest`, `enhancedDocumentVerificationRequest` and `residencyDocumentVerificationRequest` build each request without sending it, as `BiometricOperations.biometricKycRequest` does.

### Changed

* `smileLinks().update(...)` (`PUT /v3/smile_links/{refId}`) is now retried on a connection error or a retryable status, like other retryable operations, matching the Python and PHP SDKs. The update sends no emails or webhooks and bills nothing, so a repeat is safe.
* The retry backoff base is now 500 ms instead of 250 ms, the base the other SDKs use. The delay before retry `n` (counting from 0) is 500 ms × 2ⁿ plus up to 100 ms of jitter, capped at 10 seconds. A `Retry-After` header still takes precedence.

## [13.4.0] - 2026-12-02

### Added

* `services().resetIdNumberRateLimit(params)` — `POST /v3/services/id_number_rate_limit_reset`. Clears the rate limit block on one ID number and returns `RateLimitResetResponse`. The token carries no product claim. It is never retried.

## [13.3.0] - 2026-12-01

### Added

* `address()` resource: `verify(params)` — `POST /v3/address`. Returns `AddressAcceptedResponse`; the result goes to the callback URL. The token is bound to the `address_verification` product.
* `phone()` resource: `verify(params)` — `POST /v3/phone`. Returns `AcceptedResponse`; the result goes to the callback URL. The token is bound to the `phone_number_verification` product.
* `smileLinks()` resource for the Smile Link operations, whose tokens carry no product claim:
  * `create(params)` — `POST /v3/smile_links`. Returns `SmileLinkCreated`.
  * `get(refId)` — `GET /v3/smile_links/{refId}`. Returns `SmileLinkResource`.
  * `update(refId, params)` — `PUT /v3/smile_links/{refId}`. Changes `id_types` and/or `is_disabled` and returns `SmileLinkResource`.
  * `list()` and `list(params)` — `GET /v3/smile_links`. Returns `SmileLinkListResponse` with per-link job stats. `get` and `list` are retried; `create` and `update` are not.
* `BasicKycResult` and `OneTimeAmlCallback` gain `getUserId()`, `getResponseSignature()` and `getResponseTimestamp()`. They return the `User-ID`, `Response-Signature` and `Response-Timestamp` headers of the `verifySync` and `oneTimeSync` responses, or null when absent, and are null on a result parsed from a callback payload. The SDK does not verify the signature.

## [13.2.0] - 2026-11-24

### Added

* `basicKyc()` resource for the Basic KYC operations in spec `v3.1215.0`:
  * `verify(params)` — `POST /v3/basic_kyc`. Returns `AcceptedResponse`; the result goes to the callback URL.
  * `verifySync(params)` — `POST /v3/basic_kyc/sync`. Returns the terminal `BasicKycResult`. It is never retried, because a retry would bill a second lookup. It never sends the client's default callback URL, because the sync endpoint ignores `callback_url`.
* Tokens for both Basic KYC paths are bound to the `basic_kyc` product.
* `SmileIDException.getJobId()` returns the job ID from the `SmileID-Job-ID` response header, or null when the response had none. It is set on every error raised from an HTTP response, including `UnexpectedResponseException`. On a Basic KYC sync 408, 424 or 500 with a job ID, or an AML sync 500 with a job ID, read the outcome with `verifications().retrieve(e.getJobId())` instead of resubmitting. Each HTTP error class gains a constructor that takes the job ID, and `ErrorParser` gains `parse(statusCode, rawBody, requestId, jobId)`.
* `BasicKycResult.getJobId()` and `OneTimeAmlCallback.getJobId()` return the job ID from the `SmileID-Job-ID` header of the `verifySync` and `oneTimeSync` responses. They are null when the result was parsed from a callback payload.
* `ApiRequest.Builder.jobIdFromHeader(boolean)` copies the `SmileID-Job-ID` response header into the result's `job_id`.
* `ApiRequest.Builder.headerField(header, field)` copies a response header into a success body's field when the header is present, and `headerOnlyField(header, field)` always sets the field from the header (null when absent). `ApiRequest.getHeaderFields()` and `getHeaderOnlyFields()` return them.
* `enhancedKyc().verifySync(params)` — `POST /v3/enhanced_kyc/sync`. Takes the existing `EnhancedKycParams` and returns the terminal `EnhancedKycResult`, the same payload the async callback carries. `getJobId()` and `getUserId()` come from the `SmileID-Job-ID` and `User-ID` headers, falling back to the body's `job_id` and `user_id`. `getResponseSignature()` and `getResponseTimestamp()` return the `Response-Signature` and `Response-Timestamp` headers, or null when absent, so callers can check them with their own webhook verification code; the SDK does not verify them. The spec leaves the payload open, so the result also has typed getters for `status`, `message`, `reason` and `kyc_receipt`, and keeps every other field in `getAdditionalProperties()`. The call is never retried, because a retry would bill a second lookup: on a 408, 424 or 500 with a job ID, read the outcome with `verifications().retrieve(e.getJobId())`. It never sends the client's default callback URL, because the sync endpoint ignores `callback_url`. `KycOperations.enhancedKycSync(transport, params, options)` is the matching operation function.

## [13.1.0] - 2026-11-19

### Added

* `aml()` resource for the AML operations in spec `v3.1192.0`:
  * `oneTime(params)` — `POST /v3/aml`. Returns `OneTimeAmlAcceptedResponse`; the result goes to the callback URL.
  * `oneTimeSync(params)` and `oneTimeSync(params, idempotencyKey, options)` — `POST /v3/aml/sync`. Returns the terminal `OneTimeAmlCallback`. With an idempotency key (sent as `SmileID-Idempotency-Key`) the call is retried like other idempotent calls.
  * `monitoring(params)` — `POST /v3/aml/monitoring`. Returns `AcceptedResponse`.
  * `monitoringNews(jobId, reference, params)` — `GET /v3/aml/monitoring/{job_id}/news/{reference}`. Returns `AmlMonitoringNewsResponse`.
* Tokens for `/v3/aml` and `/v3/aml/sync` are bound to the `one_time_aml` product. Tokens for `/v3/aml/monitoring` and for the news lookup under it are bound to the `aml` product. The product of each path now comes from the spec's `x-smile-token-product` (`OperationProducts`) instead of a hand-kept table.

## [13.0.0] - 2026-11-09

This is a major version because it removes `useEnrolledImage` from `AuthenticationParams`. Version 12.2.0 was never published; its changes are in this release.

### Breaking changes

* `AuthenticationParams.useEnrolledImage` is removed. Send the selfie and liveness images to `biometric().authenticate()`, or use `biometricKyc().verifyWithEnrolledImage(params)` to verify against the enrolled selfie.
* A `userId` that is empty or has leading or trailing whitespace now throws `ValidationException` before sending. Trim the value before you pass it.
* A 401 response is no longer retried with a new token. Catch `AuthenticationException` and check your partner ID and API key.

### Changed

* Each request mints its own token, bound to that request's `userId` and product, instead of reusing one cached token.
* The `Transport` throws `UnexpectedResponseException` when the token response has no token, and the token request carries the caller's `RequestOptions` timeout.

### Added

* `BiometricKycResource.verifyWithEnrolledImage(params)` with `userId` verifies against the user's enrolled selfie; the grant is bound into the job's token and the selfie and liveness images may be omitted.

## [12.1.0] - 2026-10-01

### Added

* `documents().verifyResidency()` for Residency Document Verification (`POST /v3/residency_document_verification`). `idType` is optional and defaults to `PASSPORT`.

## [12.0.0] - 2026-08-20

First public release.

### Added

- Verification products: Enhanced KYC, Biometric KYC, Document Verification,
  Enhanced Document Verification, and SmartSelfie enrollment, authentication
  and compare.
- Job status retrieval, with a `waitUntilComplete` helper that polls until a
  job reaches a decision.
- Callback replay for a job.
- Fraud reporting, and the bank codes, supported ID types and supported
  documents lookups.
- Sandbox and production environments, with a `baseUrl` override for any
  other Smile ID host.
- A typed error hierarchy under `com.smileidentity.errors`, one class per
  HTTP status plus connection and timeout failures.

[Unreleased]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.7.0...HEAD
[13.7.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.6.0...v13.7.0
[13.6.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.5.0...v13.6.0
[13.5.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.4.0...v13.5.0
[13.4.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.3.0...v13.4.0
[13.3.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.2.0...v13.3.0
[13.2.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.1.0...v13.2.0
[13.1.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v13.0.0...v13.1.0
[13.0.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v12.1.0...v13.0.0
[12.1.0]: https://github.com/smileidentity/smileid-sdk-java/compare/v12.0.0...v12.1.0
[12.0.0]: https://github.com/smileidentity/smileid-sdk-java/releases/tag/v12.0.0
