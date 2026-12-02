package com.smileidentity.generated.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Response from POST /v3/services/id_number_rate_limit_reset. */
public final class RateLimitResetResponse {

  @JsonProperty("message")
  private String message;

  @JsonProperty("status")
  private String status;

  public String getMessage() {
    return message;
  }

  public String getStatus() {
    return status;
  }
}
