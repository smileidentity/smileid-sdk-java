package com.smileidentity.generated.operations;

import com.smileidentity.client.ApiRequest;
import com.smileidentity.client.Part;
import com.smileidentity.client.RequestOptions;
import com.smileidentity.client.Transport;
import com.smileidentity.generated.models.AcceptedResponse;
import com.smileidentity.generated.models.AuthenticationParams;
import com.smileidentity.generated.models.BiometricKycParams;
import com.smileidentity.generated.models.CompareParams;
import com.smileidentity.generated.models.EnrollParams;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin operation functions for POST /v3/biometric_kyc, /v3/registration, /v3/authentication and
 * /v3/compare (spec §6.4–§6.7). None are retryable.
 */
public final class BiometricOperations {

  private BiometricOperations() {}

  public static AcceptedResponse biometricKyc(
      Transport transport, BiometricKycParams params, RequestOptions options) {
    return transport.execute(
        biometricKycRequest(transport, params, options), AcceptedResponse.class);
  }

  /** Builds the biometric_kyc request without sending it. */
  public static ApiRequest biometricKycRequest(
      Transport transport, BiometricKycParams params, RequestOptions options) {
    List<Part> parts = new ArrayList<>();
    OperationSupport.addBinary(
        parts, "selfie_image", params.getSelfieImage(), "selfie.jpg", OperationSupport.IMAGE_JPEG);
    OperationSupport.addLivenessImages(parts, params.getLivenessImages());
    OperationSupport.addText(parts, "country", params.getCountry());
    OperationSupport.addText(parts, "id_type", params.getIdType());
    OperationSupport.addText(parts, "id_number", params.getIdNumber());
    OperationSupport.addUserDetailsAndConsent(parts, params.getUserDetails(), params.getConsent());
    OperationSupport.addText(
        parts,
        "callback_url",
        OperationSupport.effectiveCallbackUrl(transport, params.getCallbackUrl(), options));
    OperationSupport.addNumber(parts, "sandbox_result", params.getSandboxResult());
    OperationSupport.addPartnerParamsAndMetadata(
        parts, params.getPartnerParams(), params.getMetadata());
    OperationSupport.addJson(parts, "device_details", params.getDeviceDetails());

    OperationSupport.addText(parts, "user_id", params.getUserId());
    return ApiRequest.builder()
        .method("POST")
        .path("/v3/biometric_kyc")
        .authenticated(true)
        .multipart(parts)
        .options(options)
        .build();
  }

  public static AcceptedResponse registration(
      Transport transport, EnrollParams params, RequestOptions options) {
    List<Part> parts = new ArrayList<>();
    OperationSupport.addBinary(
        parts, "selfie_image", params.getSelfieImage(), "selfie.jpg", OperationSupport.IMAGE_JPEG);
    OperationSupport.addLivenessImages(parts, params.getLivenessImages());
    OperationSupport.addUserDetailsAndConsent(parts, params.getUserDetails(), params.getConsent());
    OperationSupport.addText(
        parts,
        "callback_url",
        OperationSupport.effectiveCallbackUrl(transport, params.getCallbackUrl(), options));
    OperationSupport.addNumber(parts, "sandbox_result", params.getSandboxResult());
    OperationSupport.addPartnerParamsAndMetadata(
        parts, params.getPartnerParams(), params.getMetadata());
    OperationSupport.addJson(parts, "device_details", params.getDeviceDetails());

    OperationSupport.addText(parts, "user_id", params.getUserId());
    // allow_new_enroll is a token grant (set on the request below), never part of the body.
    ApiRequest request =
        ApiRequest.builder()
            .method("POST")
            .path("/v3/registration")
            .authenticated(true)
            .allowNewEnroll(Boolean.TRUE.equals(params.getAllowNewEnroll()))
            .multipart(parts)
            .options(options)
            .build();
    return transport.execute(request, AcceptedResponse.class);
  }

  public static AcceptedResponse authentication(
      Transport transport, AuthenticationParams params, RequestOptions options) {
    List<Part> parts = new ArrayList<>();
    // Routing note (§6.6): user_id goes in the body.
    OperationSupport.addText(parts, "user_id", params.getUserId());
    OperationSupport.addBinary(
        parts, "selfie_image", params.getSelfieImage(), "selfie.jpg", OperationSupport.IMAGE_JPEG);
    OperationSupport.addLivenessImages(parts, params.getLivenessImages());
    OperationSupport.addUserDetailsAndConsent(parts, params.getUserDetails(), params.getConsent());
    OperationSupport.addText(
        parts,
        "callback_url",
        OperationSupport.effectiveCallbackUrl(transport, params.getCallbackUrl(), options));
    OperationSupport.addNumber(parts, "sandbox_result", params.getSandboxResult());
    OperationSupport.addPartnerParamsAndMetadata(
        parts, params.getPartnerParams(), params.getMetadata());
    OperationSupport.addJson(parts, "device_details", params.getDeviceDetails());

    ApiRequest request =
        ApiRequest.builder()
            .method("POST")
            .path("/v3/authentication")
            .authenticated(true)
            .multipart(parts)
            .options(options)
            .build();
    return transport.execute(request, AcceptedResponse.class);
  }

  public static AcceptedResponse compare(
      Transport transport, CompareParams params, RequestOptions options) {
    List<Part> parts = new ArrayList<>();
    OperationSupport.addBinary(
        parts, "selfie_image", params.getSelfieImage(), "selfie.jpg", OperationSupport.IMAGE_JPEG);
    OperationSupport.addBinary(
        parts,
        "comparison_image",
        params.getComparisonImage(),
        "comparison.jpg",
        OperationSupport.IMAGE_JPEG);
    if (params.getComparisonImageType() != null) {
      OperationSupport.addText(
          parts, "comparison_image_type", params.getComparisonImageType().wireValue());
    }
    OperationSupport.addUserDetailsAndConsent(parts, params.getUserDetails(), params.getConsent());
    OperationSupport.addLivenessImages(parts, params.getLivenessImages());
    // Routing note (§6.7): user_id is an optional body field. allow_new_enroll is a token grant.
    OperationSupport.addText(parts, "user_id", params.getUserId());
    OperationSupport.addText(
        parts,
        "callback_url",
        OperationSupport.effectiveCallbackUrl(transport, params.getCallbackUrl(), options));
    OperationSupport.addNumber(parts, "sandbox_result", params.getSandboxResult());
    OperationSupport.addPartnerParamsAndMetadata(
        parts, params.getPartnerParams(), params.getMetadata());
    OperationSupport.addJson(parts, "device_details", params.getDeviceDetails());

    ApiRequest request =
        ApiRequest.builder()
            .method("POST")
            .path("/v3/compare")
            .authenticated(true)
            .allowNewEnroll(Boolean.TRUE.equals(params.getAllowNewEnroll()))
            .multipart(parts)
            .options(options)
            .build();
    return transport.execute(request, AcceptedResponse.class);
  }
}
