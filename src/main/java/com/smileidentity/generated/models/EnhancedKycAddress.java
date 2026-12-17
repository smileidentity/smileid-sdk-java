package com.smileidentity.generated.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The address of an Enhanced KYC ID record, split into parts. Each part is null when the authority
 * returns only {@code address_unparsed}; {@code country} is still filled in.
 */
public final class EnhancedKycAddress {

  @JsonProperty("address_line_1")
  private String addressLine1;

  @JsonProperty("address_line_2")
  private String addressLine2;

  @JsonProperty("locality")
  private String locality;

  @JsonProperty("sub_admin_area")
  private String subAdminArea;

  @JsonProperty("main_admin_area")
  private String mainAdminArea;

  @JsonProperty("postal_code")
  private String postalCode;

  @JsonProperty("country")
  private String country;

  /** The {@code address_line_1} field; null when absent. */
  public String getAddressLine1() {
    return addressLine1;
  }

  /** The {@code address_line_2} field; null when absent. */
  public String getAddressLine2() {
    return addressLine2;
  }

  /** The {@code locality} field; null when absent. */
  public String getLocality() {
    return locality;
  }

  /** The {@code sub_admin_area} field; null when absent. */
  public String getSubAdminArea() {
    return subAdminArea;
  }

  /** The {@code main_admin_area} field; null when absent. */
  public String getMainAdminArea() {
    return mainAdminArea;
  }

  /** The {@code postal_code} field; null when absent. */
  public String getPostalCode() {
    return postalCode;
  }

  /** The {@code country} field; null when absent. */
  public String getCountry() {
    return country;
  }
}
