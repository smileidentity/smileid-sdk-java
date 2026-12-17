package com.smileidentity.generated.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The identity details submitted with an Enhanced KYC request, echoed back. {@code id_number} is
 * the number the ID authority lookup ran with, so it is null when no lookup was recorded.
 */
public final class EnhancedKycUserProvidedInfo {

  @JsonProperty("given_names")
  private String givenNames;

  @JsonProperty("last_name")
  private String lastName;

  @JsonProperty("email")
  private String email;

  @JsonProperty("phone_number")
  private String phoneNumber;

  @JsonProperty("id_number")
  private String idNumber;

  /** The {@code given_names} field; null when absent. */
  public String getGivenNames() {
    return givenNames;
  }

  /** The {@code last_name} field; null when absent. */
  public String getLastName() {
    return lastName;
  }

  /** The {@code email} field; null when absent. */
  public String getEmail() {
    return email;
  }

  /** The {@code phone_number} field; null when absent. */
  public String getPhoneNumber() {
    return phoneNumber;
  }

  /** The {@code id_number} field; null when absent. */
  public String getIdNumber() {
    return idNumber;
  }
}
