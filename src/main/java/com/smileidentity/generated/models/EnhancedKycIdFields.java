package com.smileidentity.generated.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What the ID authority returned for an Enhanced KYC lookup. A field is null when the authority
 * does not return it. {@code EnhancedKycResult.getIdFields()} is null on block and error outcomes,
 * and when no lookup was made.
 */
public final class EnhancedKycIdFields {

  @JsonProperty("first_name")
  private String firstName;

  @JsonProperty("other_names")
  private String otherNames;

  @JsonProperty("last_name")
  private String lastName;

  @JsonProperty("full_name")
  private String fullName;

  @JsonProperty("id_number")
  private String idNumber;

  @JsonProperty("date_of_birth")
  private String dateOfBirth;

  @JsonProperty("gender")
  private String gender;

  @JsonProperty("issuance_date")
  private String issuanceDate;

  @JsonProperty("is_deceased")
  private Boolean isDeceased;

  @JsonProperty("expiration_date")
  private String expirationDate;

  @JsonProperty("photo_url")
  private String photoUrl;

  @JsonProperty("phone_number")
  private String phoneNumber;

  @JsonProperty("phone_number_2")
  private String phoneNumber2;

  @JsonProperty("document_link")
  private String documentLink;

  @JsonProperty("address_unparsed")
  private String addressUnparsed;

  @JsonProperty("secondary_id_number")
  private String secondaryIdNumber;

  @JsonProperty("nationality")
  private String nationality;

  @JsonProperty("country_of_birth")
  private String countryOfBirth;

  @JsonProperty("place_of_birth")
  private String placeOfBirth;

  @JsonProperty("place_of_issuance")
  private String placeOfIssuance;

  @JsonProperty("occupation")
  private String occupation;

  @JsonProperty("email")
  private String email;

  @JsonProperty("title")
  private String title;

  @JsonProperty("date_of_death")
  private String dateOfDeath;

  @JsonProperty("id_status")
  private String idStatus;

  @JsonProperty("region_of_origin")
  private String regionOfOrigin;

  @JsonProperty("local_area_of_origin")
  private String localAreaOfOrigin;

  @JsonProperty("marital_status")
  private String maritalStatus;

  @JsonProperty("address")
  private EnhancedKycAddress address;

  /** The {@code first_name} field; null when absent. */
  public String getFirstName() {
    return firstName;
  }

  /** The {@code other_names} field; null when absent. */
  public String getOtherNames() {
    return otherNames;
  }

  /** The {@code last_name} field; null when absent. */
  public String getLastName() {
    return lastName;
  }

  /** The {@code full_name} field; null when absent. */
  public String getFullName() {
    return fullName;
  }

  /** The {@code id_number} field; null when absent. */
  public String getIdNumber() {
    return idNumber;
  }

  /** The {@code date_of_birth} field; null when absent. */
  public String getDateOfBirth() {
    return dateOfBirth;
  }

  /** The {@code gender} field; null when absent. */
  public String getGender() {
    return gender;
  }

  /** The {@code issuance_date} field; null when absent. */
  public String getIssuanceDate() {
    return issuanceDate;
  }

  /** The {@code is_deceased} field; null when absent. */
  public Boolean getIsDeceased() {
    return isDeceased;
  }

  /** The {@code expiration_date} field; null when absent. */
  public String getExpirationDate() {
    return expirationDate;
  }

  /** The {@code photo_url} field; null when absent. */
  public String getPhotoUrl() {
    return photoUrl;
  }

  /** The {@code phone_number} field; null when absent. */
  public String getPhoneNumber() {
    return phoneNumber;
  }

  /** The {@code phone_number_2} field; null when absent. */
  public String getPhoneNumber2() {
    return phoneNumber2;
  }

  /** The {@code document_link} field; null when absent. */
  public String getDocumentLink() {
    return documentLink;
  }

  /** The {@code address_unparsed} field; null when absent. */
  public String getAddressUnparsed() {
    return addressUnparsed;
  }

  /** The {@code secondary_id_number} field; null when absent. */
  public String getSecondaryIdNumber() {
    return secondaryIdNumber;
  }

  /** The {@code nationality} field; null when absent. */
  public String getNationality() {
    return nationality;
  }

  /** The {@code country_of_birth} field; null when absent. */
  public String getCountryOfBirth() {
    return countryOfBirth;
  }

  /** The {@code place_of_birth} field; null when absent. */
  public String getPlaceOfBirth() {
    return placeOfBirth;
  }

  /** The {@code place_of_issuance} field; null when absent. */
  public String getPlaceOfIssuance() {
    return placeOfIssuance;
  }

  /** The {@code occupation} field; null when absent. */
  public String getOccupation() {
    return occupation;
  }

  /** The {@code email} field; null when absent. */
  public String getEmail() {
    return email;
  }

  /** The {@code title} field; null when absent. */
  public String getTitle() {
    return title;
  }

  /** The {@code date_of_death} field; null when absent. */
  public String getDateOfDeath() {
    return dateOfDeath;
  }

  /** The {@code id_status} field; null when absent. */
  public String getIdStatus() {
    return idStatus;
  }

  /** The {@code region_of_origin} field; null when absent. */
  public String getRegionOfOrigin() {
    return regionOfOrigin;
  }

  /** The {@code local_area_of_origin} field; null when absent. */
  public String getLocalAreaOfOrigin() {
    return localAreaOfOrigin;
  }

  /** The {@code marital_status} field; null when absent. */
  public String getMaritalStatus() {
    return maritalStatus;
  }

  /** The {@code address} field; null when absent. */
  public EnhancedKycAddress getAddress() {
    return address;
  }
}
