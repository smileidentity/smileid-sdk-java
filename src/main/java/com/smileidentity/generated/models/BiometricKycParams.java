package com.smileidentity.generated.models;

import com.smileidentity.helpers.BinaryInput;
import java.util.List;
import java.util.Map;

/** Request parameters for POST /v3/biometric_kyc (spec §6.4). */
public final class BiometricKycParams {

  private final BinaryInput selfieImage;
  private final List<BinaryInput> livenessImages;
  private final Consent consent;
  private final String country;
  private final String idType;
  private final String idNumber;
  private final UserDetails userDetails;
  private final String callbackUrl;
  private final Number sandboxResult;
  private final Map<String, String> partnerParams;
  private final List<MetadataEntry> metadata;
  private final List<DeviceDetailEntry> deviceDetails;
  private final String userId;

  private BiometricKycParams(Builder b) {
    this.selfieImage = b.selfieImage;
    this.livenessImages = b.livenessImages;
    this.consent = b.consent;
    this.country = b.country;
    this.idType = b.idType;
    this.idNumber = b.idNumber;
    this.userDetails = b.userDetails;
    this.callbackUrl = b.callbackUrl;
    this.sandboxResult = b.sandboxResult;
    this.partnerParams = b.partnerParams;
    this.metadata = b.metadata;
    this.deviceDetails = b.deviceDetails;
    this.userId = b.userId;
  }

  public static Builder builder() {
    return new Builder();
  }

  public BinaryInput getSelfieImage() {
    return selfieImage;
  }

  public List<BinaryInput> getLivenessImages() {
    return livenessImages;
  }

  public Consent getConsent() {
    return consent;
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

  public UserDetails getUserDetails() {
    return userDetails;
  }

  public String getCallbackUrl() {
    return callbackUrl;
  }

  public Number getSandboxResult() {
    return sandboxResult;
  }

  public Map<String, String> getPartnerParams() {
    return partnerParams;
  }

  public List<MetadataEntry> getMetadata() {
    return metadata;
  }

  public List<DeviceDetailEntry> getDeviceDetails() {
    return deviceDetails;
  }

  public String getUserId() {
    return userId;
  }

  public static final class Builder {
    private BinaryInput selfieImage;
    private List<BinaryInput> livenessImages;
    private Consent consent;
    private String country;
    private String idType;
    private String idNumber;
    private UserDetails userDetails;
    private String callbackUrl;
    private Number sandboxResult;
    private Map<String, String> partnerParams;
    private List<MetadataEntry> metadata;
    private List<DeviceDetailEntry> deviceDetails;
    private String userId;

    public Builder selfieImage(BinaryInput selfieImage) {
      this.selfieImage = selfieImage;
      return this;
    }

    public Builder livenessImages(List<BinaryInput> livenessImages) {
      this.livenessImages = livenessImages;
      return this;
    }

    public Builder consent(Consent consent) {
      this.consent = consent;
      return this;
    }

    public Builder country(String country) {
      this.country = country;
      return this;
    }

    public Builder idType(String idType) {
      this.idType = idType;
      return this;
    }

    public Builder idNumber(String idNumber) {
      this.idNumber = idNumber;
      return this;
    }

    public Builder userDetails(UserDetails userDetails) {
      this.userDetails = userDetails;
      return this;
    }

    public Builder callbackUrl(String callbackUrl) {
      this.callbackUrl = callbackUrl;
      return this;
    }

    /** Sandbox only (spec §6.4). */
    public Builder sandboxResult(Number sandboxResult) {
      this.sandboxResult = sandboxResult;
      return this;
    }

    public Builder partnerParams(Map<String, String> partnerParams) {
      this.partnerParams = partnerParams;
      return this;
    }

    public Builder metadata(List<MetadataEntry> metadata) {
      this.metadata = metadata;
      return this;
    }

    /**
     * Details of the end user's device. Smile ID reads only the entry named {@code ip}. Send either
     * this or {@code metadata}, not both.
     */
    public Builder deviceDetails(List<DeviceDetailEntry> deviceDetails) {
      this.deviceDetails = deviceDetails;
      return this;
    }

    /** Sent as the {@code user_id} body field, and as the token's user. */
    public Builder userId(String userId) {
      this.userId = userId;
      return this;
    }

    public BiometricKycParams build() {
      return new BiometricKycParams(this);
    }
  }
}
