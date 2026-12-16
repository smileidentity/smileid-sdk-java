package com.smileidentity.generated.operations;

import com.smileidentity.client.ApiRequest;
import com.smileidentity.client.Part;
import com.smileidentity.client.RequestOptions;
import com.smileidentity.client.Transport;
import com.smileidentity.generated.models.AcceptedResponse;
import com.smileidentity.generated.models.DocumentVerificationParams;
import com.smileidentity.generated.models.EnhancedDocumentVerificationParams;
import com.smileidentity.generated.models.ResidencyDocumentVerificationParams;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin operation functions for POST /v3/document_verification and POST
 * /v3/enhanced_document_verification (spec §6.2, §6.3), and POST
 * /v3/residency_document_verification. Not retryable.
 */
public final class DocumentOperations {

  private DocumentOperations() {}

  public static AcceptedResponse documentVerification(
      Transport transport, DocumentVerificationParams params, RequestOptions options) {
    return transport.execute(
        documentVerificationRequest(transport, params, options), AcceptedResponse.class);
  }

  /** Builds the documentVerification request without sending it. */
  public static ApiRequest documentVerificationRequest(
      Transport transport, DocumentVerificationParams params, RequestOptions options) {
    List<Part> parts = new ArrayList<>();
    OperationSupport.addBinary(
        parts, "selfie_image", params.getSelfieImage(), "selfie.jpg", OperationSupport.IMAGE_JPEG);
    OperationSupport.addLivenessImages(parts, params.getLivenessImages());
    OperationSupport.addDocumentBinary(parts, "document", params.getDocument(), "document.jpg");
    OperationSupport.addDocumentBinary(
        parts, "document_back", params.getDocumentBack(), "document_back.jpg");
    OperationSupport.addText(parts, "country", params.getCountry());
    OperationSupport.addText(parts, "id_type", params.getIdType());
    OperationSupport.addUserDetailsAndConsent(parts, params.getUserDetails(), params.getConsent());
    OperationSupport.addText(
        parts,
        "callback_url",
        OperationSupport.effectiveCallbackUrl(transport, params.getCallbackUrl(), options));
    OperationSupport.addPartnerParamsAndMetadata(
        parts, params.getPartnerParams(), params.getMetadata());
    OperationSupport.addJson(parts, "device_details", params.getDeviceDetails());

    OperationSupport.addText(parts, "user_id", params.getUserId());
    return ApiRequest.builder()
        .method("POST")
        .path("/v3/document_verification")
        .authenticated(true)
        .multipart(parts)
        .options(options)
        .build();
  }

  public static AcceptedResponse enhancedDocumentVerification(
      Transport transport, EnhancedDocumentVerificationParams params, RequestOptions options) {
    return transport.execute(
        enhancedDocumentVerificationRequest(transport, params, options), AcceptedResponse.class);
  }

  /** Builds the enhancedDocumentVerification request without sending it. */
  public static ApiRequest enhancedDocumentVerificationRequest(
      Transport transport, EnhancedDocumentVerificationParams params, RequestOptions options) {
    List<Part> parts = new ArrayList<>();
    OperationSupport.addBinary(
        parts, "selfie_image", params.getSelfieImage(), "selfie.jpg", OperationSupport.IMAGE_JPEG);
    OperationSupport.addLivenessImages(parts, params.getLivenessImages());
    OperationSupport.addDocumentBinary(parts, "document", params.getDocument(), "document.jpg");
    OperationSupport.addDocumentBinary(
        parts, "document_back", params.getDocumentBack(), "document_back.jpg");
    OperationSupport.addText(parts, "country", params.getCountry());
    OperationSupport.addText(parts, "id_type", params.getIdType());
    OperationSupport.addUserDetailsAndConsent(parts, params.getUserDetails(), params.getConsent());
    OperationSupport.addText(
        parts,
        "callback_url",
        OperationSupport.effectiveCallbackUrl(transport, params.getCallbackUrl(), options));
    OperationSupport.addPartnerParamsAndMetadata(
        parts, params.getPartnerParams(), params.getMetadata());
    OperationSupport.addJson(parts, "device_details", params.getDeviceDetails());

    OperationSupport.addText(parts, "user_id", params.getUserId());
    return ApiRequest.builder()
        .method("POST")
        .path("/v3/enhanced_document_verification")
        .authenticated(true)
        .multipart(parts)
        .options(options)
        .build();
  }

  public static AcceptedResponse residencyDocumentVerification(
      Transport transport, ResidencyDocumentVerificationParams params, RequestOptions options) {
    return transport.execute(
        residencyDocumentVerificationRequest(transport, params, options), AcceptedResponse.class);
  }

  /** Builds the residencyDocumentVerification request without sending it. */
  public static ApiRequest residencyDocumentVerificationRequest(
      Transport transport, ResidencyDocumentVerificationParams params, RequestOptions options) {
    List<Part> parts = new ArrayList<>();
    OperationSupport.addBinary(
        parts, "selfie_image", params.getSelfieImage(), "selfie.jpg", OperationSupport.IMAGE_JPEG);
    OperationSupport.addLivenessImages(parts, params.getLivenessImages());
    OperationSupport.addDocumentBinary(parts, "document", params.getDocument(), "document.jpg");
    OperationSupport.addDocumentBinary(
        parts, "document_back", params.getDocumentBack(), "document_back.jpg");
    OperationSupport.addDocumentBinary(parts, "visa", params.getVisa(), "visa.jpg");
    OperationSupport.addText(parts, "country", params.getCountry());
    OperationSupport.addText(parts, "id_type", params.getIdType());
    OperationSupport.addUserDetailsAndConsent(parts, params.getUserDetails(), params.getConsent());
    OperationSupport.addText(
        parts,
        "callback_url",
        OperationSupport.effectiveCallbackUrl(transport, params.getCallbackUrl(), options));
    OperationSupport.addPartnerParamsAndMetadata(
        parts, params.getPartnerParams(), params.getMetadata());
    OperationSupport.addJson(parts, "device_details", params.getDeviceDetails());

    OperationSupport.addText(parts, "user_id", params.getUserId());
    return ApiRequest.builder()
        .method("POST")
        .path("/v3/residency_document_verification")
        .authenticated(true)
        .multipart(parts)
        .options(options)
        .build();
  }
}
