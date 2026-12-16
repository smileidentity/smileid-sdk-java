package com.smileidentity.generated.models;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Result of an Enhanced KYC verification: the body of the POST /v3/enhanced_kyc/sync 200 response,
 * which is the same payload the async job POSTs to the callback URL. {@code status} is "clear",
 * "attention", "block" or "error".
 *
 * <p>Any field the spec does not define is kept, as parsed JSON, in {@link
 * #getAdditionalProperties()}.
 */
public final class EnhancedKycResult {

  @JsonProperty("job_id")
  private String jobId;

  @JsonProperty("user_id")
  private String userId;

  @JsonProperty("status")
  private String status;

  @JsonProperty("message")
  private String message;

  @JsonProperty("reason")
  private String reason;

  @JsonProperty("kyc_receipt")
  private String kycReceipt;

  @JsonProperty("response_signature")
  private String responseSignature;

  @JsonProperty("response_timestamp")
  private String responseTimestamp;

  @JsonProperty("created_at")
  private String createdAt;

  @JsonProperty("completed_at")
  private String completedAt;

  @JsonProperty("product")
  private String product;

  @JsonProperty("partner_params")
  private Map<String, Object> partnerParams;

  @JsonProperty("id_fields")
  private EnhancedKycIdFields idFields;

  @JsonProperty("user_provided_info")
  private EnhancedKycUserProvidedInfo userProvidedInfo;

  @JsonProperty("consent")
  private Map<String, Object> consent;

  @JsonProperty("antifraud")
  private Map<String, Object> antifraud;

  @JsonProperty("device_signals")
  private Map<String, Object> deviceSignals;

  private final Map<String, Object> additionalProperties = new LinkedHashMap<>();

  /**
   * The Smile job id for this verification. On the POST /v3/enhanced_kyc/sync result it comes from
   * the {@code SmileID-Job-ID} response header, falling back to the body's {@code job_id} when the
   * header is absent.
   */
  public String getJobId() {
    return jobId;
  }

  /**
   * The partner-facing user id. On the POST /v3/enhanced_kyc/sync result it comes from the {@code
   * User-ID} response header, falling back to the body's {@code user_id} when the header is absent.
   */
  public String getUserId() {
    return userId;
  }

  public String getStatus() {
    return status;
  }

  public String getMessage() {
    return message;
  }

  /** Why the job landed where it did; null for a clear outcome. */
  public String getReason() {
    return reason;
  }

  public String getKycReceipt() {
    return kycReceipt;
  }

  /**
   * The {@code Response-Signature} header of the POST /v3/enhanced_kyc/sync response, or null when
   * it was absent. It is the same signature a webhook carries, so you can check it with your own
   * webhook verification code. The SDK does not verify it.
   */
  public String getResponseSignature() {
    return responseSignature;
  }

  /**
   * The {@code Response-Timestamp} header of the POST /v3/enhanced_kyc/sync response, the timestamp
   * the signature was computed against, or null when it was absent.
   */
  public String getResponseTimestamp() {
    return responseTimestamp;
  }

  /** When the verification started, as an ISO 8601 date-time. */
  public String getCreatedAt() {
    return createdAt;
  }

  /** When the verification reached its outcome, as an ISO 8601 date-time; null when absent. */
  public String getCompletedAt() {
    return completedAt;
  }

  /** Always {@code enhanced_kyc}. */
  public String getProduct() {
    return product;
  }

  /** The {@code partner_params} from the request, echoed back; null when none were sent. */
  public Map<String, Object> getPartnerParams() {
    return partnerParams == null ? null : Collections.unmodifiableMap(partnerParams);
  }

  /**
   * What the ID authority returned for this ID. Null on block and error outcomes, and when no
   * lookup was made.
   */
  public EnhancedKycIdFields getIdFields() {
    return idFields;
  }

  /** The identity details submitted with the request, echoed back. */
  public EnhancedKycUserProvidedInfo getUserProvidedInfo() {
    return userProvidedInfo;
  }

  /** The ISO 27560 consent record for this verification, keyed by its wire names. */
  public Map<String, Object> getConsent() {
    return consent == null ? null : Collections.unmodifiableMap(consent);
  }

  /**
   * Fraud risk score and triggered indicator groups, keyed by wire name. Null on an error outcome,
   * and when no risk was scored.
   */
  public Map<String, Object> getAntifraud() {
    return antifraud == null ? null : Collections.unmodifiableMap(antifraud);
  }

  /**
   * Device, fingerprint, location and network signals recorded with the request, keyed by wire
   * name. {@code device_details} holds the IP address sent in the request and where it was. Null on
   * an errored job.
   */
  public Map<String, Object> getDeviceSignals() {
    return deviceSignals == null ? null : Collections.unmodifiableMap(deviceSignals);
  }

  /** Every other field of the payload, keyed by its wire name. Never null; read-only. */
  public Map<String, Object> getAdditionalProperties() {
    return Collections.unmodifiableMap(additionalProperties);
  }

  @JsonAnySetter
  private void setAdditionalProperty(String name, Object value) {
    additionalProperties.put(name, value);
  }
}
