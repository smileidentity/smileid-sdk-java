package com.smileidentity.generated.models;

/** Request parameters for POST /v3/services/id_number_rate_limit_reset. All three are required. */
public final class RateLimitResetParams {

  private final String country;
  private final String idType;
  private final String idNumber;

  private RateLimitResetParams(Builder b) {
    this.country = b.country;
    this.idType = b.idType;
    this.idNumber = b.idNumber;
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getCountry() {
    return country;
  }

  public String getIdType() {
    return idType;
  }

  public String getIdNumber() {
    return idNumber;
  }

  public static final class Builder {
    private String country;
    private String idType;
    private String idNumber;

    /** ISO 3166-1 alpha-2 code of the country that issued the ID. */
    public Builder country(String country) {
      this.country = country;
      return this;
    }

    /** The ID type code of the blocked ID number. */
    public Builder idType(String idType) {
      this.idType = idType;
      return this;
    }

    /** The blocked ID number. */
    public Builder idNumber(String idNumber) {
      this.idNumber = idNumber;
      return this;
    }

    public RateLimitResetParams build() {
      return new RateLimitResetParams(this);
    }
  }
}
