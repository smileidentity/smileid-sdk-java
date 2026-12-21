package com.smileidentity.client;

import com.smileidentity.errors.ValidationException;
import com.smileidentity.generated.models.AcceptedResponse;
import com.smileidentity.generated.models.DocumentVerificationParams;
import com.smileidentity.generated.models.EnhancedDocumentVerificationParams;
import com.smileidentity.generated.models.ResidencyDocumentVerificationParams;
import com.smileidentity.generated.operations.DocumentOperations;
import com.smileidentity.helpers.Validators;

/** {@code client.documents()} — document verification endpoints (spec §4, §6.2, §6.3). */
public final class DocumentsResource {

  private final Transport transport;

  DocumentsResource(Transport transport) {
    this.transport = transport;
  }

  /** POST /v3/document_verification. */
  public AcceptedResponse verify(DocumentVerificationParams params) {
    return verify(params, RequestOptions.none());
  }

  public AcceptedResponse verify(DocumentVerificationParams params, RequestOptions options) {
    Validators.requireEmailOrPhone(params.getUserDetails());
    return DocumentOperations.documentVerification(transport, params, options);
  }

  /**
   * POST /v3/document_verification, comparing the document against the user's enrolled selfie. The
   * grant is bound into this job's token, which names {@code params.getUserId()}, so a user ID is
   * required. The selfie image is not sent, because the API ignores it. Liveness images may be
   * omitted, or sent to be checked against the enrolled selfie.
   */
  public AcceptedResponse verifyWithEnrolledImage(DocumentVerificationParams params) {
    return verifyWithEnrolledImage(params, RequestOptions.none());
  }

  public AcceptedResponse verifyWithEnrolledImage(
      DocumentVerificationParams params, RequestOptions options) {
    Validators.requireEmailOrPhone(params.getUserDetails());
    requireEnrolledUser(params.getUserId());
    return sendWithEnrolledImage(
        DocumentOperations.documentVerificationRequest(transport, params, options));
  }

  /** POST /v3/enhanced_document_verification — id_type is required (spec §6.3). */
  public AcceptedResponse verifyEnhanced(EnhancedDocumentVerificationParams params) {
    return verifyEnhanced(params, RequestOptions.none());
  }

  public AcceptedResponse verifyEnhanced(
      EnhancedDocumentVerificationParams params, RequestOptions options) {
    Validators.requireEmailOrPhone(params.getUserDetails());
    Validators.requireIdType(params.getIdType());
    return DocumentOperations.enhancedDocumentVerification(transport, params, options);
  }

  /**
   * POST /v3/enhanced_document_verification against the user's enrolled selfie. See {@link
   * #verifyWithEnrolledImage(DocumentVerificationParams)}.
   */
  public AcceptedResponse verifyEnhancedWithEnrolledImage(
      EnhancedDocumentVerificationParams params) {
    return verifyEnhancedWithEnrolledImage(params, RequestOptions.none());
  }

  public AcceptedResponse verifyEnhancedWithEnrolledImage(
      EnhancedDocumentVerificationParams params, RequestOptions options) {
    Validators.requireEmailOrPhone(params.getUserDetails());
    Validators.requireIdType(params.getIdType());
    requireEnrolledUser(params.getUserId());
    return sendWithEnrolledImage(
        DocumentOperations.enhancedDocumentVerificationRequest(transport, params, options));
  }

  /** POST /v3/residency_document_verification — passport plus the visa endorsed in it. */
  public AcceptedResponse verifyResidency(ResidencyDocumentVerificationParams params) {
    return verifyResidency(params, RequestOptions.none());
  }

  public AcceptedResponse verifyResidency(
      ResidencyDocumentVerificationParams params, RequestOptions options) {
    Validators.requireEmailOrPhone(params.getUserDetails());
    Validators.requireResidencyInputs(params.getIdType(), params.getVisa());
    return DocumentOperations.residencyDocumentVerification(
        transport, withPassportDefault(params), options);
  }

  /**
   * POST /v3/residency_document_verification against the user's enrolled selfie. See {@link
   * #verifyWithEnrolledImage(DocumentVerificationParams)}.
   */
  public AcceptedResponse verifyResidencyWithEnrolledImage(
      ResidencyDocumentVerificationParams params) {
    return verifyResidencyWithEnrolledImage(params, RequestOptions.none());
  }

  public AcceptedResponse verifyResidencyWithEnrolledImage(
      ResidencyDocumentVerificationParams params, RequestOptions options) {
    Validators.requireEmailOrPhone(params.getUserDetails());
    Validators.requireResidencyInputs(params.getIdType(), params.getVisa());
    requireEnrolledUser(params.getUserId());
    return sendWithEnrolledImage(
        DocumentOperations.residencyDocumentVerificationRequest(
            transport, withPassportDefault(params), options));
  }

  private static void requireEnrolledUser(String userId) {
    if (userId == null || userId.isEmpty()) {
      throw new ValidationException("user_id is required when use_enrolled_image is true");
    }
  }

  // With the grant the API compares the document against the enrolled selfie and ignores a
  // selfie_image, so none is sent.
  private AcceptedResponse sendWithEnrolledImage(ApiRequest request) {
    return transport.execute(request.withoutPart("selfie_image"), AcceptedResponse.class, true);
  }

  // Applied here rather than in generated/ so regeneration cannot drop it.
  private static ResidencyDocumentVerificationParams withPassportDefault(
      ResidencyDocumentVerificationParams p) {
    if (p.getIdType() != null && !p.getIdType().isEmpty()) {
      return p;
    }
    return ResidencyDocumentVerificationParams.builder()
        .selfieImage(p.getSelfieImage())
        .livenessImages(p.getLivenessImages())
        .document(p.getDocument())
        .documentBack(p.getDocumentBack())
        .visa(p.getVisa())
        .consent(p.getConsent())
        .country(p.getCountry())
        .idType("PASSPORT")
        .userDetails(p.getUserDetails())
        .callbackUrl(p.getCallbackUrl())
        .partnerParams(p.getPartnerParams())
        .metadata(p.getMetadata())
        .deviceDetails(p.getDeviceDetails())
        .userId(p.getUserId())
        .build();
  }
}
