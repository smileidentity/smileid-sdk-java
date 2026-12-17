package com.smileidentity.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smileidentity.client.MultipartParser.TestPart;
import com.smileidentity.errors.ApiException;
import com.smileidentity.errors.ConflictException;
import com.smileidentity.errors.InvalidRequestException;
import com.smileidentity.errors.NotFoundException;
import com.smileidentity.errors.PaymentRequiredException;
import com.smileidentity.errors.PermissionException;
import com.smileidentity.errors.SmileIDException;
import com.smileidentity.errors.ValidationException;
import com.smileidentity.generated.models.AcceptedResponse;
import com.smileidentity.generated.models.AmlMonitoringNewsParams;
import com.smileidentity.generated.models.AmlMonitoringNewsResponse;
import com.smileidentity.generated.models.AmlMonitoringParams;
import com.smileidentity.generated.models.AmlPersonMatch;
import com.smileidentity.generated.models.AuthenticationParams;
import com.smileidentity.generated.models.BasicKycParams;
import com.smileidentity.generated.models.BasicKycResult;
import com.smileidentity.generated.models.BiometricKycParams;
import com.smileidentity.generated.models.CompareParams;
import com.smileidentity.generated.models.ComparisonImageType;
import com.smileidentity.generated.models.Consent;
import com.smileidentity.generated.models.DocumentVerificationParams;
import com.smileidentity.generated.models.EnhancedDocumentVerificationParams;
import com.smileidentity.generated.models.EnhancedKycIdFields;
import com.smileidentity.generated.models.EnhancedKycParams;
import com.smileidentity.generated.models.EnhancedKycResult;
import com.smileidentity.generated.models.EnhancedKycUserProvidedInfo;
import com.smileidentity.generated.models.EnrollParams;
import com.smileidentity.generated.models.FraudReason;
import com.smileidentity.generated.models.JobStatus;
import com.smileidentity.generated.models.MetadataEntry;
import com.smileidentity.generated.models.OneTimeAmlAcceptedResponse;
import com.smileidentity.generated.models.OneTimeAmlCallback;
import com.smileidentity.generated.models.OneTimeAmlParams;
import com.smileidentity.generated.models.RateLimitResetParams;
import com.smileidentity.generated.models.RateLimitResetResponse;
import com.smileidentity.generated.models.ReplayCallbackResponse;
import com.smileidentity.generated.models.ReplayParams;
import com.smileidentity.generated.models.ReportFraudParams;
import com.smileidentity.generated.models.ReportUserFraudResponse;
import com.smileidentity.generated.models.ResidencyDocumentVerificationParams;
import com.smileidentity.generated.models.SupportedDocumentsParams;
import com.smileidentity.generated.models.UserDetails;
import com.smileidentity.helpers.BinaryInput;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Spec §6 golden fixtures: for each of the 14 operations, the serialized request matches the spec
 * (field names, destinations, multipart structure, header routing) and the golden responses parse.
 */
class GoldenFixturesTest {

  private static final String GOLDEN_CONSENT_JSON =
      "{\"granted\":true,\"granted_at\":\"2026-03-06T12:00:00.000Z\",\"notice_language\":\"EN\","
          + "\"notice_privacy_policy_url\":\"https://example.com/privacy\"}";
  private static final String ACCEPTED_UPPER =
      "{\"status\":\"Accepted\",\"message\":\"Request accepted and queued for processing.\","
          + "\"job_id\":\"job_01h8x9y2z3a4b5c6d7e8f9g0h1\",\"user_id\":\"user_01h8x9y2z3a4b5c6d7e8f9g0h1\"}";
  private static final String ACCEPTED_LOWER =
      "{\"status\":\"accepted\",\"message\":\"Request accepted and queued for processing.\","
          + "\"job_id\":\"job_01h8x9y2z3a4b5c6d7e8f9g0h1\",\"user_id\":\"user_01h8x9y2z3a4b5c6d7e8f9g0h1\","
          + "\"created_at\":\"2026-03-10T12:00:00.000Z\"}";
  private static final String JOB_ID = "job_01h8x9y2z3a4b5c6d7e8f9g0h1";

  private MockWebServer server;
  private SmileID smile;

  @BeforeEach
  void setUp() throws Exception {
    server = TestSupport.tlsServer();
    smile = TestSupport.client(server);
  }

  @AfterEach
  void tearDown() throws Exception {
    server.shutdown();
  }

  private void enqueueToken() {
    server.enqueue(
        TestSupport.tokenResponse(TestSupport.jwtWithExp(Instant.now().getEpochSecond() + 3600)));
  }

  private static Consent goldenConsent() {
    return Consent.granted("2026-03-06T12:00:00.000Z", "EN", "https://example.com/privacy");
  }

  private static UserDetails johnWithEmail() {
    return UserDetails.builder()
        .givenNames("John")
        .lastName("Doe")
        .email("john@example.com")
        .build();
  }

  private static UserDetails johnWithPhone() {
    return UserDetails.builder()
        .givenNames("John")
        .lastName("Doe")
        .phoneNumber("+2348012345678")
        .build();
  }

  private static List<BinaryInput> livenessImages(int count) {
    List<BinaryInput> images = new ArrayList<>();
    for (int i = 1; i <= count; i++) {
      images.add(BinaryInput.of(("fake-liveness-" + i).getBytes(StandardCharsets.UTF_8)));
    }
    return images;
  }

  // ---------------------------------------------------------------- 6.1 enhanced_kyc

  @Test
  void enhancedKycVerifyMatchesTheGoldenRequest() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_UPPER));

    AcceptedResponse accepted =
        smile
            .enhancedKyc()
            .verify(
                EnhancedKycParams.builder()
                    .country("NG")
                    .idType("NIN")
                    .idNumber("12345678901")
                    .userDetails(johnWithEmail())
                    .consent(goldenConsent())
                    .userId("user_01h8x9y2z3a4b5c6d7e8f9g0h1")
                    .build());

    server.takeRequest(); // token
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/enhanced_kyc", r.getPath());
    assertNull(r.getHeader("User-ID"), "user_id is a body field, not a header");
    assertNotNull(r.getHeader("SmileID-Token"));
    assertNull(r.getHeader("SmileID-Partner-ID"), "no Partner-ID header on enhanced_kyc");

    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user_01h8x9y2z3a4b5c6d7e8f9g0h1", MultipartParser.single(parts, "user_id").body);
    assertEquals("NG", MultipartParser.single(parts, "country").body);
    assertEquals("NIN", MultipartParser.single(parts, "id_type").body);
    assertEquals("12345678901", MultipartParser.single(parts, "id_number").body);
    TestPart userDetails = MultipartParser.single(parts, "user_details");
    assertEquals("application/json", baseType(userDetails.contentType));
    assertEquals(
        "{\"given_names\":\"John\",\"last_name\":\"Doe\",\"email\":\"john@example.com\"}",
        userDetails.body);
    TestPart consent = MultipartParser.single(parts, "consent");
    assertEquals("application/json", baseType(consent.contentType));
    assertEquals(GOLDEN_CONSENT_JSON, consent.body);
    // Scalar parts have no content type on the wire.
    assertNull(MultipartParser.single(parts, "country").contentType);
    // No parts invented for absent optionals.
    assertFalse(MultipartParser.has(parts, "callback_url"));

    assertTrue(accepted.isAccepted());
    assertEquals(JOB_ID, accepted.getJobId());
  }

  @Test
  void enhancedKycOptionalFieldsAreSerializedWhenPresent() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_UPPER));

    Map<String, String> partnerParams = new LinkedHashMap<>();
    partnerParams.put("order_ref", "ref-42");
    smile
        .enhancedKyc()
        .verify(
            EnhancedKycParams.builder()
                .country("NG")
                .idType("BANK_ACCOUNT")
                .idNumber("0123456789")
                .bankCode("044")
                .operator("MTN")
                .callbackUrl("https://app.example.com/cb")
                .partnerParams(partnerParams)
                .metadata(Arrays.asList(new MetadataEntry("source", "sdk-test")))
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals("044", MultipartParser.single(parts, "bank_code").body);
    assertEquals("MTN", MultipartParser.single(parts, "operator").body);
    assertEquals("https://app.example.com/cb", MultipartParser.single(parts, "callback_url").body);
    TestPart pp = MultipartParser.single(parts, "partner_params");
    assertEquals("application/json", baseType(pp.contentType));
    assertEquals("{\"order_ref\":\"ref-42\"}", pp.body);
    TestPart metadata = MultipartParser.single(parts, "metadata");
    assertEquals("application/json", baseType(metadata.contentType));
    assertEquals("[{\"name\":\"source\",\"value\":\"sdk-test\"}]", metadata.body);
  }

  @Test
  void defaultCallbackUrlIsUsedWhenACallOmitsCallbackUrl() throws Exception {
    SmileID withDefault =
        TestSupport.clientBuilder(server)
            .defaultCallbackUrl("https://app.example.com/default")
            .build();
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_UPPER));

    withDefault
        .enhancedKyc()
        .verify(
            EnhancedKycParams.builder()
                .country("NG")
                .idType("NIN")
                .idNumber("12345678901")
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals(
        "https://app.example.com/default", MultipartParser.single(parts, "callback_url").body);
  }

  @Test
  void requestOptionsCallbackUrlOverridesParamsAndDefault() throws Exception {
    SmileID withDefault =
        TestSupport.clientBuilder(server)
            .defaultCallbackUrl("https://app.example.com/default")
            .build();
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_UPPER));

    withDefault
        .enhancedKyc()
        .verify(
            EnhancedKycParams.builder()
                .country("NG")
                .idType("NIN")
                .idNumber("12345678901")
                .callbackUrl("https://app.example.com/from-params")
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .build(),
            RequestOptions.builder().callbackUrl("https://app.example.com/override").build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals(
        "https://app.example.com/override", MultipartParser.single(parts, "callback_url").body);
  }

  // ---------------------------------------------------------------- 6.2 document_verification

  @Test
  void documentVerificationMatchesTheGoldenRequest() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    AcceptedResponse accepted =
        smile
            .documents()
            .verify(
                DocumentVerificationParams.builder()
                    .selfieImage(
                        BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8))
                            .withFilename("selfie.jpg"))
                    .livenessImages(livenessImages(6))
                    .document(
                        BinaryInput.of("fake-document".getBytes(StandardCharsets.UTF_8))
                            .withFilename("doc.jpg"))
                    .country("NG")
                    .userDetails(johnWithPhone())
                    .consent(goldenConsent())
                    .userId("user_01h8x9y2z3a4b5c6d7e8f9g0h1")
                    .build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("/v3/document_verification", r.getPath());
    assertNull(r.getHeader("SmileID-Partner-ID"), "the spec defines no Partner-ID header");
    assertNull(r.getHeader("User-ID"), "user_id is a body field, not a header");

    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user_01h8x9y2z3a4b5c6d7e8f9g0h1", MultipartParser.single(parts, "user_id").body);
    TestPart selfie = MultipartParser.single(parts, "selfie_image");
    assertEquals("image/jpeg", baseType(selfie.contentType));
    assertEquals("selfie.jpg", selfie.filename);
    assertEquals("fake-selfie", selfie.body);

    // Repeated liveness_images parts, same field name, never CSV or indexed (§5.3.4).
    List<TestPart> liveness = MultipartParser.byName(parts, "liveness_images");
    assertEquals(6, liveness.size());
    for (TestPart frame : liveness) {
      assertEquals("image/jpeg", baseType(frame.contentType));
      assertNotNull(frame.filename);
    }
    assertEquals("fake-liveness-1", liveness.get(0).body);
    assertEquals("fake-liveness-6", liveness.get(5).body);
    assertFalse(MultipartParser.has(parts, "liveness_images[0]"));
    assertFalse(MultipartParser.has(parts, "liveness_images[]"));

    TestPart document = MultipartParser.single(parts, "document");
    assertEquals("image/jpeg", baseType(document.contentType));
    assertEquals("doc.jpg", document.filename);
    assertEquals("NG", MultipartParser.single(parts, "country").body);
    assertFalse(MultipartParser.has(parts, "id_type"), "id_type omitted means auto-classify");
    assertFalse(MultipartParser.has(parts, "document_back"));
    assertEquals(
        "{\"given_names\":\"John\",\"last_name\":\"Doe\",\"phone_number\":\"+2348012345678\"}",
        MultipartParser.single(parts, "user_details").body);
    assertEquals(GOLDEN_CONSENT_JSON, MultipartParser.single(parts, "consent").body);

    assertTrue(accepted.isAccepted(), "lowercase 'accepted' must normalize");
    assertEquals("2026-03-10T12:00:00.000Z", accepted.getCreatedAt());
  }

  @Test
  void documentBackSupportsPngContentType() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    smile
        .documents()
        .verify(
            DocumentVerificationParams.builder()
                .selfieImage(BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8)))
                .livenessImages(livenessImages(6))
                .document(
                    BinaryInput.of(
                            new ByteArrayInputStream("front-png".getBytes(StandardCharsets.UTF_8)))
                        .withContentType("image/png")
                        .withFilename("front.png"))
                .documentBack(
                    BinaryInput.of("back-png".getBytes(StandardCharsets.UTF_8))
                        .withContentType("image/png")
                        .withFilename("back.png"))
                .country("NG")
                .idType("PASSPORT")
                .userDetails(johnWithPhone())
                .consent(goldenConsent())
                .build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals("image/png", baseType(MultipartParser.single(parts, "document").contentType));
    assertEquals("front-png", MultipartParser.single(parts, "document").body);
    TestPart back = MultipartParser.single(parts, "document_back");
    assertEquals("image/png", baseType(back.contentType));
    assertEquals("back.png", back.filename);
    assertEquals("PASSPORT", MultipartParser.single(parts, "id_type").body);
  }

  // ------------------------------------------- 6.3 enhanced_document_verification

  @Test
  void enhancedDocumentVerificationSendsNoPartnerIdHeaderAndRequiresIdType() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    smile
        .documents()
        .verifyEnhanced(
            EnhancedDocumentVerificationParams.builder()
                .selfieImage(BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8)))
                .livenessImages(livenessImages(7))
                .document(BinaryInput.of("fake-document".getBytes(StandardCharsets.UTF_8)))
                .country("NG")
                .idType("PASSPORT")
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("/v3/enhanced_document_verification", r.getPath());
    assertNull(r.getHeader("SmileID-Partner-ID"), "the spec defines no Partner-ID header");
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("PASSPORT", MultipartParser.single(parts, "id_type").body);
    assertEquals(7, MultipartParser.byName(parts, "liveness_images").size());
  }

  // ------------------------------------------- residency_document_verification

  @Test
  void residencyDocumentVerificationDefaultsIdTypeToPassport() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    smile
        .documents()
        .verifyResidency(
            ResidencyDocumentVerificationParams.builder()
                .selfieImage(BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8)))
                .livenessImages(livenessImages(7))
                .document(BinaryInput.of("fake-document".getBytes(StandardCharsets.UTF_8)))
                .visa(BinaryInput.of("fake-visa".getBytes(StandardCharsets.UTF_8)))
                .country("ZA")
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .userId("user_res_1")
                .build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("/v3/residency_document_verification", r.getPath());
    assertNull(r.getHeader("SmileID-Partner-ID"), "the spec defines no Partner-ID header");
    assertNull(r.getHeader("User-ID"));
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user_res_1", MultipartParser.single(parts, "user_id").body);
    assertEquals("PASSPORT", MultipartParser.single(parts, "id_type").body);
    assertEquals("fake-visa", MultipartParser.single(parts, "visa").body);
    assertEquals(7, MultipartParser.byName(parts, "liveness_images").size());
  }

  // ---------------------------------------------------------------- 6.4 biometric_kyc

  @Test
  void biometricKycMatchesTheGoldenContract() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    smile
        .biometricKyc()
        .verify(
            BiometricKycParams.builder()
                .selfieImage(BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8)))
                .livenessImages(livenessImages(6))
                .country("NG")
                .idType("NIN")
                .idNumber("12345678901")
                .sandboxResult(0)
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .userId("user_01h8x9y2z3a4b5c6d7e8f9g0h1")
                .build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("/v3/biometric_kyc", r.getPath());
    assertNull(r.getHeader("SmileID-Partner-ID"), "the spec defines no Partner-ID header");
    assertNull(r.getHeader("User-ID"), "user_id is a body field, not a header");
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user_01h8x9y2z3a4b5c6d7e8f9g0h1", MultipartParser.single(parts, "user_id").body);
    assertEquals("NIN", MultipartParser.single(parts, "id_type").body);
    assertEquals("12345678901", MultipartParser.single(parts, "id_number").body);
    assertEquals("0", MultipartParser.single(parts, "sandbox_result").body);
    assertEquals(6, MultipartParser.byName(parts, "liveness_images").size());
  }

  @Test
  void biometricKycWithEnrolledImageSendsTheGrantOnTheTokenOnly() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    smile
        .biometricKyc()
        .verifyWithEnrolledImage(
            BiometricKycParams.builder()
                .country("NG")
                .idType("NIN")
                .idNumber("12345678901")
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .userId("user_01h8x9y2z3a4b5c6d7e8f9g0h1")
                .build());

    List<TestPart> claims = MultipartParser.parse(server.takeRequest());
    assertEquals("true", MultipartParser.single(claims, "use_enrolled_image").body);
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertFalse(MultipartParser.has(parts, "use_enrolled_image"));
    assertFalse(MultipartParser.has(parts, "selfie_image"));
    assertFalse(MultipartParser.has(parts, "liveness_images"));
  }

  // ---------------------------------------------------------------- 6.5 registration

  @Test
  void biometricEnrollPostsToRegistrationWithoutPartnerIdHeader() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_UPPER));

    AcceptedResponse accepted =
        smile
            .biometric()
            .enroll(
                EnrollParams.builder()
                    .selfieImage(BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8)))
                    .livenessImages(livenessImages(8))
                    .allowNewEnroll(true)
                    .userDetails(johnWithEmail())
                    .consent(goldenConsent())
                    .userId("user_enroll_1")
                    .build());

    List<TestPart> claims = MultipartParser.parse(server.takeRequest());
    assertEquals("true", MultipartParser.single(claims, "allow_new_enroll").body);
    assertEquals("user_enroll_1", MultipartParser.single(claims, "user_id").body);
    assertEquals("smart_selfie_registration", MultipartParser.single(claims, "product").body);
    assertFalse(MultipartParser.has(claims, "use_enrolled_image"));
    RecordedRequest r = server.takeRequest();
    assertEquals("/v3/registration", r.getPath());
    assertNull(r.getHeader("SmileID-Partner-ID"));
    assertNull(r.getHeader("User-ID"), "user_id travels in the body, not the legacy header");
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user_enroll_1", MultipartParser.single(parts, "user_id").body);
    assertFalse(MultipartParser.has(parts, "allow_new_enroll"), "the grant is a token claim only");
    assertEquals(8, MultipartParser.byName(parts, "liveness_images").size());
    assertTrue(accepted.isAccepted());
  }

  // ---------------------------------------------------------------- 6.6 authentication

  @Test
  void biometricAuthenticateSendsUserIdInTheBodyNotTheHeader() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_UPPER));

    smile
        .biometric()
        .authenticate(
            AuthenticationParams.builder()
                .userId("user_auth_001")
                .selfieImage(BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8)))
                .livenessImages(livenessImages(6))
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("/v3/authentication", r.getPath());
    assertNull(r.getHeader("User-ID"), "authentication routes user_id to the body (§6.6)");
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user_auth_001", MultipartParser.single(parts, "user_id").body);
    assertEquals(6, MultipartParser.byName(parts, "liveness_images").size());
  }

  // ---------------------------------------------------------------- 6.7 compare

  @Test
  void biometricCompareMatchesTheGoldenContract() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_UPPER));

    smile
        .biometric()
        .compare(
            CompareParams.builder()
                .selfieImage(BinaryInput.of("fake-selfie".getBytes(StandardCharsets.UTF_8)))
                .comparisonImage(
                    BinaryInput.of("fake-comparison".getBytes(StandardCharsets.UTF_8))
                        .withFilename("comparison.jpg"))
                .comparisonImageType(ComparisonImageType.ID_PHOTO)
                .userId("user_compare_1")
                .userDetails(johnWithEmail())
                .consent(goldenConsent())
                .build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("/v3/compare", r.getPath());
    assertNull(r.getHeader("User-ID"), "compare routes user_id to the body (§6.7)");
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("ID_PHOTO", MultipartParser.single(parts, "comparison_image_type").body);
    TestPart comparison = MultipartParser.single(parts, "comparison_image");
    assertEquals("image/jpeg", baseType(comparison.contentType));
    assertEquals("comparison.jpg", comparison.filename);
    assertEquals("user_compare_1", MultipartParser.single(parts, "user_id").body);
    assertFalse(MultipartParser.has(parts, "liveness_images"), "liveness optional on compare");
  }

  // ---------------------------------------------------------------- 6.8 status

  @Test
  void verificationsRetrieveIsAnAuthenticatedGet() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            200,
            "{\"status\":\"clear\",\"job_id\":\"job_01h2xcejqtf2nbrexx3vqjhp41\","
                + "\"user_id\":\"user_01h8x9y2z3a4b5c6d7e8f9g0h1\","
                + "\"message\":\"Job completed\","
                + "\"created_at\":\"2026-07-07T12:34:56.000Z\"}"));

    JobStatus status = smile.verifications().retrieve("job_01h2xcejqtf2nbrexx3vqjhp41");

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("GET", r.getMethod());
    assertEquals("/v3/status/job_01h2xcejqtf2nbrexx3vqjhp41", r.getPath());
    assertNotNull(r.getHeader("SmileID-Token"));
    assertTrue(status.isComplete());
    assertEquals("clear", status.getStatus());
    assertEquals("Job completed", status.getMessage());
    assertEquals("2026-07-07T12:34:56.000Z", status.getCreatedAt());
  }

  @Test
  void idStatusSendsSandboxStatusOnlyWhenSet() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.idStatusOk());
    enqueueToken();
    server.enqueue(TestSupport.idStatusOk());

    smile.services().idStatus("NG", "NIN", "offline", RequestOptions.none());
    smile.services().idStatus("NG", "NIN", null, RequestOptions.none());

    server.takeRequest();
    assertEquals(
        "/v3/services/id_status?country=NG&id_type=NIN&sandbox_status=offline",
        server.takeRequest().getPath());
    server.takeRequest();
    assertEquals("/v3/services/id_status?country=NG&id_type=NIN", server.takeRequest().getPath());
  }

  @Test
  void verificationsRetrieveParsesProcessing202() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            202,
            "{\"status\":\"processing\",\"job_id\":\"job_01h2xcejqtf2nbrexx3vqjhp41\","
                + "\"user_id\":\"user_01h8x9y2z3a4b5c6d7e8f9g0h1\","
                + "\"message\":\"Verification is still processing\"}"));
    JobStatus status = smile.verifications().retrieve("job_01h2xcejqtf2nbrexx3vqjhp41");
    assertTrue(status.isProcessing());
  }

  @Test
  void verificationsRetrieveReturnsNotFoundJobStatusInsteadOfRaising() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            404,
            "{\"status\":\"not_found\",\"job_id\":\"job_01h2xcejqtf2nbrexx3vqjhp41\","
                + "\"user_id\":\"unknown\",\"message\":\"Verification not found\"}"));
    JobStatus status = smile.verifications().retrieve("job_01h2xcejqtf2nbrexx3vqjhp41");
    assertTrue(status.isNotFound());
    assertEquals("unknown", status.getUserId());
  }

  // ---------------------------------------------------------------- 6.10 replay

  @Test
  void replayWithOverrideSendsMultipartWithOneCallbackUrlPart() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            202,
            "{\"status\":\"accepted\",\"job_id\":\"job_01h2xcejqtf2nbrexx3vqjhp41\","
                + "\"user_id\":\"test-user\",\"message\":\"Callback replay queued successfully.\"}"));

    ReplayCallbackResponse response =
        smile
            .verifications()
            .replay(
                "job_01h2xcejqtf2nbrexx3vqjhp41",
                ReplayParams.builder().callbackUrl("https://app.example.com/cb").build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/replay/job_01h2xcejqtf2nbrexx3vqjhp41", r.getPath());
    // Corrected contract: the backend takes multipart/form-data, not JSON.
    assertTrue(
        r.getHeader("Content-Type").startsWith("multipart/form-data"),
        "replay body is multipart, got " + r.getHeader("Content-Type"));
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals(1, parts.size(), "exactly one part");
    TestPart callback = MultipartParser.single(parts, "callback_url");
    assertEquals("https://app.example.com/cb", callback.body);
    assertNull(callback.contentType, "scalar text part has no content type");
    assertEquals("accepted", response.getStatus());
    assertEquals("test-user", response.getUserId());
  }

  @Test
  void replayWithoutOverrideSendsNoBody() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            202,
            "{\"status\":\"accepted\",\"job_id\":\"job_01h2xcejqtf2nbrexx3vqjhp41\","
                + "\"user_id\":\"test-user\",\"message\":\"Callback replay queued successfully.\"}"));
    smile.verifications().replay("job_01h2xcejqtf2nbrexx3vqjhp41");
    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    // OkHttp requires a RequestBody on POST, so this is a zero-length body with no Content-Type.
    assertEquals(0, r.getBodySize());
    assertNull(r.getHeader("Content-Type"));
  }

  @Test
  void replayConflictRaisesConflictErrorAndIsNeverRetried() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            409,
            "{\"status\":\"Conflict\",\"message\":\"Verification is still processing. "
                + "Callbacks can only be replayed for completed verifications.\"}"));

    ConflictException e =
        assertThrows(
            ConflictException.class,
            () -> smile.verifications().replay("job_01h2xcejqtf2nbrexx3vqjhp41"));
    assertEquals(409, e.getStatusCode());
    assertEquals(2, server.getRequestCount(), "409 must not be retried");
  }

  // ---------------------------------------------------------------- 6.11 report_fraud

  @Test
  void reportFraudIsMultipartWithConditionalFields() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            202,
            "{\"status\":\"accepted\",\"message\":\"Fraud report accepted\",\"user_id\":\"user-123\"}"));

    ReportUserFraudResponse response =
        smile
            .users()
            .reportFraud(
                "user-123",
                ReportFraudParams.builder()
                    .isFraud(true)
                    .reason(FraudReason.ACCOUNT_TAKEOVER)
                    .notes("Suspicious takeover pattern")
                    .reportedBy("fraud-team@example.com")
                    .build());

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/users/user-123/report_fraud", r.getPath());
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("true", MultipartParser.single(parts, "is_fraud").body);
    assertEquals("ACCOUNT_TAKEOVER", MultipartParser.single(parts, "reason").body);
    assertEquals("Suspicious takeover pattern", MultipartParser.single(parts, "notes").body);
    assertEquals("fraud-team@example.com", MultipartParser.single(parts, "reported_by").body);
    assertEquals("accepted", response.getStatus());
    assertEquals("user-123", response.getUserId());
  }

  @Test
  void flagFraudWrapperSetsIsFraudTrue() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            202,
            "{\"status\":\"accepted\",\"message\":\"Fraud report accepted\",\"user_id\":\"user-123\"}"));

    smile
        .users()
        .flagFraud("user-123", FraudReason.DOCUMENT_FORGERY, null, "fraud-team@example.com");

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals("true", MultipartParser.single(parts, "is_fraud").body);
    assertEquals("DOCUMENT_FORGERY", MultipartParser.single(parts, "reason").body);
    assertFalse(MultipartParser.has(parts, "notes"));
  }

  @Test
  void clearFraudWrapperSetsIsFraudFalseWithNotes() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            202,
            "{\"status\":\"accepted\",\"message\":\"Fraud report accepted\",\"user_id\":\"user-123\"}"));

    smile.users().clearFraud("user-123", "False positive after review", "fraud-team@example.com");

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals("false", MultipartParser.single(parts, "is_fraud").body);
    assertEquals("False positive after review", MultipartParser.single(parts, "notes").body);
    assertFalse(MultipartParser.has(parts, "reason"));
  }

  // ---------------------------------------------------------------- 6.12–6.15 services

  @Test
  void servicesQueriesCarryTheirQueryParameters() throws Exception {
    server.enqueue(TestSupport.json(200, "{\"bank_codes\":[]}"));
    server.enqueue(TestSupport.json(200, "{\"id_types\":[]}"));
    server.enqueue(TestSupport.json(200, "{\"valid_documents\":[]}"));
    enqueueToken();
    server.enqueue(TestSupport.idStatusOk());

    smile.services().bankCodes("NG");
    smile.services().supportedIdTypes("NG");
    smile
        .services()
        .supportedDocuments(
            SupportedDocumentsParams.builder()
                .continent("AFRICA")
                .countryCode("NG")
                .locale("en-GB")
                .build());
    smile.services().idStatus("NG", "NIN");

    assertEquals("/v3/services/bank_codes?country=NG", server.takeRequest().getPath());
    assertEquals("/v3/services/supported_id_types?country=NG", server.takeRequest().getPath());
    assertEquals(
        "/v3/services/supported_documents?continent=AFRICA&country_code=NG&locale=en-GB",
        server.takeRequest().getPath());
    server.takeRequest(); // token
    RecordedRequest idStatus = server.takeRequest();
    assertEquals("/v3/services/id_status?country=NG&id_type=NIN", idStatus.getPath());
    assertNotNull(idStatus.getHeader("SmileID-Token"));
  }

  @Test
  void resetIdNumberRateLimitIsMultipartWithTokenAndNoProduct() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(200, "{\"message\":\"Rate limit reset successful\",\"status\":\"OK\"}"));

    RateLimitResetResponse response =
        smile
            .services()
            .resetIdNumberRateLimit(
                RateLimitResetParams.builder()
                    .country("NG")
                    .idType("BVN")
                    .idNumber("00000000000")
                    .build());

    RecordedRequest token = server.takeRequest();
    assertFalse(token.getBody().readUtf8().contains("product"));
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/services/id_number_rate_limit_reset", r.getPath());
    assertNotNull(r.getHeader("SmileID-Token"));
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals(3, parts.size());
    assertEquals("NG", MultipartParser.single(parts, "country").body);
    assertEquals("BVN", MultipartParser.single(parts, "id_type").body);
    assertEquals("00000000000", MultipartParser.single(parts, "id_number").body);
    assertEquals("Rate limit reset successful", response.getMessage());
    assertEquals("OK", response.getStatus());
  }

  @Test
  void resetIdNumberRateLimitIsNotRetried() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            500,
            "{\"message\":\"An unexpected error occurred.\",\"status\":\"Internal Server Error\"}"));
    assertThrows(
        SmileIDException.class,
        () ->
            smile
                .services()
                .resetIdNumberRateLimit(
                    RateLimitResetParams.builder()
                        .country("NG")
                        .idType("BVN")
                        .idNumber("1")
                        .build()));
    assertEquals(2, server.getRequestCount());
  }

  // ---------------------------------------------------------------- §7 through the transport

  @Test
  void servicesErrorCodeShapeRaisesPermissionErrorWithCode() throws Exception {
    server.enqueue(
        TestSupport.json(
            403, "{\"error\":\"You are not authorized to do that.\",\"code\":\"2413\"}"));
    PermissionException e =
        assertThrows(PermissionException.class, () -> smile.services().bankCodes());
    assertEquals(403, e.getStatusCode());
    assertEquals("2413", e.getCode());
    assertEquals("You are not authorized to do that.", e.getMessage());
  }

  @Test
  void idStatusReorderedErrorShapeRaisesInvalidRequest() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            400, "{\"message\":\"\\\"country\\\" is required\",\"status\":\"Bad Request\"}"));
    InvalidRequestException e =
        assertThrows(InvalidRequestException.class, () -> smile.services().idStatus("", "NIN"));
    assertEquals("\"country\" is required", e.getMessage());
    assertEquals("Bad Request", e.getStatus());
  }

  @Test
  void entry402RaisesPaymentRequired() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            402, "{\"status\":\"Payment Required\",\"message\":\"Insufficient wallet balance.\"}"));
    PaymentRequiredException e =
        assertThrows(
            PaymentRequiredException.class,
            () ->
                smile
                    .enhancedKyc()
                    .verify(
                        EnhancedKycParams.builder()
                            .country("NG")
                            .idType("NIN")
                            .idNumber("12345678901")
                            .userDetails(johnWithEmail())
                            .consent(goldenConsent())
                            .build()));
    assertInstanceOf(PaymentRequiredException.class, e);
    assertEquals(402, e.getStatusCode());
    assertEquals("Insufficient wallet balance.", e.getMessage());
  }

  // ---------------------------------------------------------------- AML

  private static final String ONE_TIME_ACCEPTED =
      "{\"status\":\"accepted\",\"message\":\"Job submitted successfully\","
          + "\"job_id\":\"job_01h8x9y2z3a4b5c6d7e8f9g0h1\","
          + "\"user_id\":\"user_01h8x9y2z3a4b5c6d7e8f9g0h1\"}";

  private static final String ONE_TIME_RESULT =
      "{\"status\":\"block\",\"message\":\"Screening completed: potential matches identified.\","
          + "\"reason\":\"aml_match_found\",\"created_at\":\"2026-07-20T12:00:00.000Z\","
          + "\"completed_at\":\"2026-07-20T12:00:01.000Z\",\"product\":\"one_time_aml\","
          + "\"partner_params\":{\"order_id\":\"ORD-1\"},\"kyc_receipt\":\"https://receipts.example.com/r\","
          + "\"strict_match\":true,\"no_of_persons_found\":2,\"people\":["
          + "{\"name\":\"Gbenga Afolabi\",\"addresses\":[\"12 Marina Road, Lagos\"],\"aliases\":[\"G. Afolabi\"],"
          + "\"associations\":[],\"dates_of_birth\":[\"1990-05-14\"],\"enforcement_actions\":[],"
          + "\"nationalities\":[\"Nigeria\"],\"sanctions\":[{\"list\":\"OFAC SDN\"}],"
          + "\"pep\":{\"pep_level\":1,\"political_positions\":[\"Member of Parliament\"],"
          + "\"sources\":[{\"url\":\"https://example.com\"}]}},"
          + "{\"name\":\"Bukola Oni\",\"news_summary\":[{\"news_category\":\"financial_crime\","
          + "\"news_category_label\":\"Financial Crime\",\"number_of_articles\":3}],"
          + "\"pep\":{\"pep_level\":null,\"political_positions\":[],\"sources\":[]}}],"
          + "\"user_provided_info\":{\"given_names\":\"Gbenga\",\"last_name\":\"Afolabi\","
          + "\"email\":\"gbenga@example.com\",\"phone_number\":null},"
          + "\"consent\":{\"granted\":true},\"antifraud\":{\"fraud_risk_level\":\"low\"},"
          + "\"device_signals\":{\"ip\":\"203.0.113.1\"}}";

  private static OneTimeAmlParams.Builder goldenOneTime() {
    return OneTimeAmlParams.builder()
        .countries(Arrays.asList("NG", "KE"))
        .fullName("John Doe")
        .userDetails(johnWithEmail())
        .consent(goldenConsent());
  }

  @Test
  void oneTimeAmlMatchesTheGoldenRequest() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ONE_TIME_ACCEPTED));

    OneTimeAmlAcceptedResponse accepted =
        smile
            .aml()
            .oneTime(
                goldenOneTime()
                    .userId("user-1234")
                    .birthYear("1990")
                    .strictMatch(false)
                    .aliases(Arrays.asList("Johnny Doe"))
                    .searchExistingUser(false)
                    .callbackUrl("https://example.com/callback")
                    .partnerParams(Collections.singletonMap("order_id", "ORD-1"))
                    .metadata(Arrays.asList(new MetadataEntry("k", "v")))
                    .build());

    RecordedRequest tokenRequest = server.takeRequest();
    List<TestPart> claims = MultipartParser.parse(tokenRequest);
    assertEquals("user-1234", MultipartParser.single(claims, "user_id").body);
    assertEquals("one_time_aml", MultipartParser.single(claims, "product").body);
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/aml", r.getPath());
    assertNotNull(r.getHeader("SmileID-Token"));
    assertNull(r.getHeader("SmileID-Idempotency-Key"));

    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user-1234", MultipartParser.single(parts, "user_id").body);
    TestPart countries = MultipartParser.single(parts, "countries");
    assertEquals("application/json", baseType(countries.contentType));
    assertEquals("[\"NG\",\"KE\"]", countries.body);
    assertEquals("John Doe", MultipartParser.single(parts, "full_name").body);
    assertEquals("1990", MultipartParser.single(parts, "birth_year").body);
    assertEquals("false", MultipartParser.single(parts, "strict_match").body);
    assertEquals("[\"Johnny Doe\"]", MultipartParser.single(parts, "aliases").body);
    assertEquals("false", MultipartParser.single(parts, "search_existing_user").body);
    assertEquals(
        "{\"given_names\":\"John\",\"last_name\":\"Doe\",\"email\":\"john@example.com\"}",
        MultipartParser.single(parts, "user_details").body);
    assertEquals(GOLDEN_CONSENT_JSON, MultipartParser.single(parts, "consent").body);
    assertEquals(
        "https://example.com/callback", MultipartParser.single(parts, "callback_url").body);
    assertEquals("{\"order_id\":\"ORD-1\"}", MultipartParser.single(parts, "partner_params").body);
    assertEquals(
        "[{\"name\":\"k\",\"value\":\"v\"}]", MultipartParser.single(parts, "metadata").body);

    assertEquals("accepted", accepted.getStatus());
    assertEquals("Job submitted successfully", accepted.getMessage());
    assertEquals(JOB_ID, accepted.getJobId());
    assertEquals("user_01h8x9y2z3a4b5c6d7e8f9g0h1", accepted.getUserId());
  }

  @Test
  void oneTimeAmlOmitsAbsentOptionals() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ONE_TIME_ACCEPTED));

    smile.aml().oneTime(goldenOneTime().build());

    server.takeRequest(); // token
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    for (String absent :
        new String[] {
          "user_id",
          "birth_year",
          "strict_match",
          "aliases",
          "search_existing_user",
          "callback_url",
          "partner_params",
          "metadata"
        }) {
      assertFalse(MultipartParser.has(parts, absent), absent);
    }
  }

  @Test
  void oneTimeAmlSyncParsesTheTerminalResultAndSendsTheIdempotencyKey() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(200, ONE_TIME_RESULT)
            .setHeader("SmileID-Job-ID", JOB_ID)
            .setHeader("Response-Signature", "sig"));

    OneTimeAmlCallback result =
        smile
            .aml()
            .oneTimeSync(
                goldenOneTime().build(), "kuda-onboarding-8f14e45fceea167a", RequestOptions.none());

    List<TestPart> claims = MultipartParser.parse(server.takeRequest());
    assertEquals("one_time_aml", MultipartParser.single(claims, "product").body);
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/aml/sync", r.getPath());
    assertEquals("kuda-onboarding-8f14e45fceea167a", r.getHeader("SmileID-Idempotency-Key"));
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("[\"NG\",\"KE\"]", MultipartParser.single(parts, "countries").body);
    assertFalse(MultipartParser.has(parts, "callback_url"), "callback_url is optional on sync");

    assertEquals(JOB_ID, result.getJobId());
    assertEquals("block", result.getStatus());
    assertEquals("Screening completed: potential matches identified.", result.getMessage());
    assertEquals("aml_match_found", result.getReason());
    assertEquals("2026-07-20T12:00:00.000Z", result.getCreatedAt());
    assertEquals("2026-07-20T12:00:01.000Z", result.getCompletedAt());
    assertEquals("one_time_aml", result.getProduct());
    assertEquals("ORD-1", result.getPartnerParams().get("order_id"));
    assertEquals("https://receipts.example.com/r", result.getKycReceipt());
    assertEquals(Boolean.TRUE, result.getStrictMatch());
    assertEquals(Integer.valueOf(2), result.getNoOfPersonsFound());
    assertEquals(2, result.getPeople().size());
    AmlPersonMatch gbenga = result.getPeople().get(0);
    assertEquals("Gbenga Afolabi", gbenga.getName());
    assertEquals(Arrays.asList("12 Marina Road, Lagos"), gbenga.getAddresses());
    assertEquals(Arrays.asList("G. Afolabi"), gbenga.getAliases());
    assertTrue(gbenga.getAssociations().isEmpty());
    assertEquals(Arrays.asList("1990-05-14"), gbenga.getDatesOfBirth());
    assertTrue(gbenga.getEnforcementActions().isEmpty());
    assertEquals(Arrays.asList("Nigeria"), gbenga.getNationalities());
    assertEquals("OFAC SDN", gbenga.getSanctions().get(0).get("list"));
    assertEquals(Integer.valueOf(1), gbenga.getPep().getPepLevel());
    assertEquals(Arrays.asList("Member of Parliament"), gbenga.getPep().getPoliticalPositions());
    assertEquals("https://example.com", gbenga.getPep().getSources().get(0).get("url"));
    assertNull(gbenga.getNewsSummary());
    AmlPersonMatch bukola = result.getPeople().get(1);
    assertNull(bukola.getPep().getPepLevel());
    AmlPersonMatch.NewsSummary news = bukola.getNewsSummary().get(0);
    assertEquals("financial_crime", news.getNewsCategory());
    assertEquals("Financial Crime", news.getNewsCategoryLabel());
    assertEquals(Integer.valueOf(3), news.getNumberOfArticles());
    OneTimeAmlCallback.UserProvidedInfo info = result.getUserProvidedInfo();
    assertEquals("Gbenga", info.getGivenNames());
    assertEquals("Afolabi", info.getLastName());
    assertEquals("gbenga@example.com", info.getEmail());
    assertNull(info.getPhoneNumber());
    assertEquals(Boolean.TRUE, result.getConsent().get("granted"));
    assertEquals("low", result.getAntifraud().get("fraud_risk_level"));
    assertEquals("203.0.113.1", result.getDeviceSignals().get("ip"));
  }

  @Test
  void oneTimeAmlSyncWithoutAKeyReturnsTheResult() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(200, ONE_TIME_RESULT));

    OneTimeAmlCallback result = smile.aml().oneTimeSync(goldenOneTime().build());

    assertEquals("block", result.getStatus());
    assertNull(result.getJobId(), "no SmileID-Job-ID header, so no job id");
    server.takeRequest(); // token
    assertNull(server.takeRequest().getHeader("SmileID-Idempotency-Key"));
  }

  @Test
  void oneTimeAmlSyncWithoutAKeyIsNeverRetriedAndSurfacesA408() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            408,
            "{\"status\":\"Request Timeout\",\"message\":\"The screening provider timed out.\"}"));

    ApiException e =
        assertThrows(ApiException.class, () -> smile.aml().oneTimeSync(goldenOneTime().build()));

    assertEquals(408, e.getStatusCode());
    assertEquals("The screening provider timed out.", e.getMessage());
    server.takeRequest(); // token
    RecordedRequest r = server.takeRequest();
    assertNull(r.getHeader("SmileID-Idempotency-Key"));
    assertEquals(2, server.getRequestCount());
  }

  @Test
  void oneTimeAmlSyncWithAKeyIsRetriedOnA408() throws Exception {
    smile.transport().setSleeper(millis -> {});
    enqueueToken();
    server.enqueue(TestSupport.json(408, "{\"status\":\"Request Timeout\",\"message\":\"slow\"}"));
    server.enqueue(TestSupport.json(200, ONE_TIME_RESULT));

    OneTimeAmlCallback result =
        smile
            .aml()
            .oneTimeSync(goldenOneTime().build(), "retry-key-0123456789", RequestOptions.none());

    assertEquals("block", result.getStatus());
    assertEquals(3, server.getRequestCount());
  }

  @Test
  void oneTimeAmlRejectsInvalidParamsBeforeSending() {
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().countries(null).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().countries(new ArrayList<>()).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().fullName(" ").build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().fullName(null).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().consent(null).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().userDetails(null).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().callbackUrl("http://example.com/cb").build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().oneTime(goldenOneTime().searchExistingUser(true).userId(" ").build()));
    assertEquals(0, server.getRequestCount());
  }

  @Test
  void oneTimeAmlSyncRejectsAMalformedIdempotencyKeyBeforeSending() {
    for (String key : new String[] {"", "too-short", "has a space-0123456", repeat('k', 129)}) {
      ValidationException e =
          assertThrows(
              ValidationException.class,
              () -> smile.aml().oneTimeSync(goldenOneTime().build(), key, RequestOptions.none()));
      assertEquals(
          "idempotency_key must be 16 to 128 characters of A-Z, a-z, 0-9, - and _", e.getMessage());
    }
    assertEquals(0, server.getRequestCount());
  }

  private static String repeat(char c, int n) {
    char[] chars = new char[n];
    java.util.Arrays.fill(chars, c);
    return new String(chars);
  }

  private static AmlMonitoringParams.Builder goldenMonitoring() {
    return AmlMonitoringParams.builder()
        .countries(Arrays.asList("NG", "GH"))
        .fullName("Jane Doe")
        .userDetails(johnWithPhone())
        .consent(goldenConsent());
  }

  @Test
  void amlMonitoringMatchesTheGoldenRequest() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    AcceptedResponse accepted =
        smile
            .aml()
            .monitoring(
                goldenMonitoring()
                    .userId("user_01h8x9y2z3a4b5c6d7e8f9g0h1")
                    .birthYear("1990")
                    .strictMatch(true)
                    .aliases(Arrays.asList("J. Doe"))
                    .searchExistingUser(false)
                    .callbackUrl("https://example.com/callback")
                    .partnerParams(Collections.singletonMap("order_id", "ORD-12345"))
                    .metadata(Arrays.asList(new MetadataEntry("k", "v")))
                    .build());

    RecordedRequest tokenRequest = server.takeRequest();
    List<TestPart> claims = MultipartParser.parse(tokenRequest);
    assertEquals("user_01h8x9y2z3a4b5c6d7e8f9g0h1", MultipartParser.single(claims, "user_id").body);
    assertEquals("aml", MultipartParser.single(claims, "product").body);
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/aml/monitoring", r.getPath());
    assertNotNull(r.getHeader("SmileID-Token"));
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals("user_01h8x9y2z3a4b5c6d7e8f9g0h1", MultipartParser.single(parts, "user_id").body);
    assertEquals("[\"NG\",\"GH\"]", MultipartParser.single(parts, "countries").body);
    assertEquals("Jane Doe", MultipartParser.single(parts, "full_name").body);
    assertEquals("1990", MultipartParser.single(parts, "birth_year").body);
    assertEquals("true", MultipartParser.single(parts, "strict_match").body);
    assertEquals("[\"J. Doe\"]", MultipartParser.single(parts, "aliases").body);
    assertEquals("false", MultipartParser.single(parts, "search_existing_user").body);
    assertEquals(
        "{\"given_names\":\"John\",\"last_name\":\"Doe\",\"phone_number\":\"+2348012345678\"}",
        MultipartParser.single(parts, "user_details").body);
    assertEquals(GOLDEN_CONSENT_JSON, MultipartParser.single(parts, "consent").body);
    assertEquals(
        "https://example.com/callback", MultipartParser.single(parts, "callback_url").body);
    assertEquals(
        "{\"order_id\":\"ORD-12345\"}", MultipartParser.single(parts, "partner_params").body);
    assertEquals(
        "[{\"name\":\"k\",\"value\":\"v\"}]", MultipartParser.single(parts, "metadata").body);

    assertTrue(accepted.isAccepted());
    assertEquals(JOB_ID, accepted.getJobId());
    assertEquals("2026-03-10T12:00:00.000Z", accepted.getCreatedAt());
  }

  @Test
  void amlMonitoringAllowsAMissingNameWhenSearchingAnExistingUser() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    smile
        .aml()
        .monitoring(
            goldenMonitoring().fullName(null).searchExistingUser(true).userId("user-1").build());

    server.takeRequest(); // token
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertFalse(MultipartParser.has(parts, "full_name"));
    assertEquals("true", MultipartParser.single(parts, "search_existing_user").body);
  }

  @Test
  void amlMonitoringRejectsInvalidParamsBeforeSending() {
    assertThrows(
        ValidationException.class,
        () -> smile.aml().monitoring(goldenMonitoring().countries(null).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().monitoring(goldenMonitoring().countries(new ArrayList<>()).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().monitoring(goldenMonitoring().fullName("").build()));
    assertThrows(
        ValidationException.class,
        () ->
            smile
                .aml()
                .monitoring(goldenMonitoring().fullName(null).searchExistingUser(false).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().monitoring(goldenMonitoring().consent(null).build()));
    assertThrows(
        ValidationException.class,
        () -> smile.aml().monitoring(goldenMonitoring().userDetails(null).build()));
    ValidationException e =
        assertThrows(
            ValidationException.class,
            () ->
                smile
                    .aml()
                    .monitoring(
                        goldenMonitoring()
                            .fullName(null)
                            .searchExistingUser(true)
                            .userId(null)
                            .build()));
    assertEquals("user_id is required when search_existing_user is true", e.getMessage());
    assertEquals(0, server.getRequestCount());
  }

  @Test
  void amlMonitoringNewsIsAnAuthenticatedGetWithQueryParameters() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            200,
            "{\"job_id\":\"a1b2c3d4e5\",\"product\":\"aml_monitoring_news\",\"user_id\":\"user_123\","
                + "\"meta\":{\"current_page\":2,\"limit\":10,\"total_count\":11},\"news\":[{"
                + "\"body\":\"Sample adverse-media content.\","
                + "\"published_date\":\"2026-01-15T12:00:00.000Z\","
                + "\"publisher\":\"Example News Publisher\",\"publisher_country_code\":\"NG\","
                + "\"title\":\"Sample AML Monitoring News Item\","
                + "\"url\":\"https://example.com/news/sample\"}]}"));

    AmlMonitoringNewsResponse response =
        smile
            .aml()
            .monitoringNews(
                "a1b2c3d4e5",
                "ref_001",
                AmlMonitoringNewsParams.builder()
                    .newsCategory("financial_crime")
                    .page(2)
                    .limit(10)
                    .build());

    List<TestPart> claims = MultipartParser.parse(server.takeRequest());
    assertEquals("aml", MultipartParser.single(claims, "product").body);
    assertEquals(1, claims.size());
    RecordedRequest r = server.takeRequest();
    assertEquals("GET", r.getMethod());
    assertEquals(
        "/v3/aml/monitoring/a1b2c3d4e5/news/ref_001?news_category=financial_crime&page=2&limit=10",
        r.getPath());
    assertNotNull(r.getHeader("SmileID-Token"));

    assertEquals("a1b2c3d4e5", response.getJobId());
    assertEquals("aml_monitoring_news", response.getProduct());
    assertEquals("user_123", response.getUserId());
    assertEquals(Integer.valueOf(2), response.getMeta().getCurrentPage());
    assertEquals(Integer.valueOf(10), response.getMeta().getLimit());
    assertEquals(Integer.valueOf(11), response.getMeta().getTotalCount());
    AmlMonitoringNewsResponse.Item item = response.getNews().get(0);
    assertEquals("Sample adverse-media content.", item.getBody());
    assertEquals("2026-01-15T12:00:00.000Z", item.getPublishedDate());
    assertEquals("Example News Publisher", item.getPublisher());
    assertEquals("NG", item.getPublisherCountryCode());
    assertEquals("Sample AML Monitoring News Item", item.getTitle());
    assertEquals("https://example.com/news/sample", item.getUrl());
  }

  @Test
  void amlMonitoringNewsOmitsPagingWhenUnsetAndEncodesPathSegments() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(200, "{\"news\":[]}"));

    smile
        .aml()
        .monitoringNews(
            "job/1",
            "ref 1",
            AmlMonitoringNewsParams.builder().newsCategory("other").build(),
            RequestOptions.none());

    server.takeRequest(); // token
    assertEquals(
        "/v3/aml/monitoring/job%2F1/news/ref%201?news_category=other",
        server.takeRequest().getPath());
  }

  @Test
  void amlMonitoringNewsRequiresANewsCategory() {
    assertThrows(
        ValidationException.class,
        () -> smile.aml().monitoringNews("job", "ref", AmlMonitoringNewsParams.builder().build()));
    assertThrows(ValidationException.class, () -> smile.aml().monitoringNews("job", "ref", null));
    AmlMonitoringNewsParams params =
        AmlMonitoringNewsParams.builder().newsCategory("other").build();
    for (String blank : new String[] {null, "", " "}) {
      assertEquals(
          "job_id is required",
          assertThrows(
                  ValidationException.class, () -> smile.aml().monitoringNews(blank, "ref", params))
              .getMessage());
      assertEquals(
          "reference is required",
          assertThrows(
                  ValidationException.class, () -> smile.aml().monitoringNews("job", blank, params))
              .getMessage());
    }
    assertEquals(0, server.getRequestCount());
  }

  @Test
  void amlMonitoringNewsNotFoundRaises() {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            404, "{\"status\":\"Not Found\",\"message\":\"REF not found for this AML job\"}"));

    NotFoundException e =
        assertThrows(
            NotFoundException.class,
            () ->
                smile
                    .aml()
                    .monitoringNews(
                        "job",
                        "ref",
                        AmlMonitoringNewsParams.builder().newsCategory("other").build()));
    assertEquals("REF not found for this AML job", e.getMessage());
  }

  private static String baseType(String contentType) {
    if (contentType == null) {
      return null;
    }
    int semicolon = contentType.indexOf(';');
    return (semicolon >= 0 ? contentType.substring(0, semicolon) : contentType).trim();
  }

  // ---------------------------------------------------------------- basic_kyc

  private static final String BASIC_KYC_RESULT =
      "{\"status\":\"attention\",\"message\":\"Verification completed: partial match.\","
          + "\"reason\":\"no_comparable_fields\",\"created_at\":\"2026-03-10T12:00:00.000Z\","
          + "\"completed_at\":\"2026-03-10T12:00:04.000Z\",\"product\":\"basic_kyc\","
          + "\"partner_params\":{\"order_id\":\"ORD-12345\"},"
          + "\"match_results\":{\"overall\":\"partial_match\",\"names\":\"transposed\","
          + "\"first_name\":\"exact_match\",\"last_name\":\"no_match\",\"other_names\":\"not_provided\","
          + "\"date_of_birth\":\"exact_match\",\"gender\":\"exact_match\","
          + "\"phone_number\":\"partial_match\",\"secondary_id_number\":\"not_provided\"},"
          + "\"user_provided_info\":{\"given_names\":\"John\",\"last_name\":\"Doe\","
          + "\"email\":\"john@example.com\",\"phone_number\":null,\"id_number\":\"12345678901\"},"
          + "\"consent\":{\"granted\":true},\"antifraud\":{\"fraud_risk_level\":\"low\"},"
          + "\"device_signals\":{\"ip\":\"203.0.113.1\"},"
          + "\"kyc_receipt\":\"https://receipts.example.com/r\"}";

  private static BasicKycParams.Builder goldenBasicKyc() {
    return BasicKycParams.builder()
        .country("NG")
        .idType("NIN")
        .idNumber("12345678901")
        .userDetails(johnWithEmail())
        .consent(goldenConsent());
  }

  private List<TestPart> takeBasicKycRequest(String path, String product) throws Exception {
    RecordedRequest token = server.takeRequest();
    assertEquals("/v3/token", token.getPath());
    List<TestPart> claims = MultipartParser.parse(token);
    assertEquals(product, MultipartParser.single(claims, "product").body);
    assertFalse(MultipartParser.has(claims, "user_id"), "Basic KYC has no user_id");
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals(path, r.getPath());
    assertNull(r.getHeader("User-ID"), "the spec defines no User-ID header for Basic KYC");
    assertNotNull(r.getHeader("SmileID-Token"));
    assertNull(r.getHeader("SmileID-Partner-ID"));
    List<TestPart> parts = MultipartParser.parse(r);
    assertFalse(MultipartParser.has(parts, "user_id"), "Basic KYC has no user_id field");
    return parts;
  }

  private static void assertGoldenBasicKycParts(List<TestPart> parts) {
    assertEquals("NG", MultipartParser.single(parts, "country").body);
    assertEquals("NIN", MultipartParser.single(parts, "id_type").body);
    assertEquals("12345678901", MultipartParser.single(parts, "id_number").body);
    TestPart userDetails = MultipartParser.single(parts, "user_details");
    assertEquals("application/json", baseType(userDetails.contentType));
    assertEquals(
        "{\"given_names\":\"John\",\"last_name\":\"Doe\",\"email\":\"john@example.com\"}",
        userDetails.body);
    TestPart consent = MultipartParser.single(parts, "consent");
    assertEquals("application/json", baseType(consent.contentType));
    assertEquals(GOLDEN_CONSENT_JSON, consent.body);
    // Scalar parts have no content type on the wire.
    assertNull(MultipartParser.single(parts, "country").contentType);
    assertNull(MultipartParser.single(parts, "id_type").contentType);
    assertNull(MultipartParser.single(parts, "id_number").contentType);
    // No parts invented for absent optionals.
    assertFalse(MultipartParser.has(parts, "callback_url"));
    assertFalse(MultipartParser.has(parts, "bank_code"));
    assertFalse(MultipartParser.has(parts, "operator"));
    assertFalse(MultipartParser.has(parts, "partner_params"));
    assertFalse(MultipartParser.has(parts, "metadata"));
  }

  @Test
  void basicKycVerifyMatchesTheGoldenRequest() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    AcceptedResponse accepted = smile.basicKyc().verify(goldenBasicKyc().build());

    List<TestPart> parts = takeBasicKycRequest("/v3/basic_kyc", "basic_kyc");
    assertGoldenBasicKycParts(parts);
    assertFalse(MultipartParser.has(parts, "user_id"));
    assertTrue(accepted.isAccepted());
    assertEquals(JOB_ID, accepted.getJobId());
  }

  @Test
  void basicKycVerifySyncMatchesTheGoldenRequestAndParsesTheResult() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(200, BASIC_KYC_RESULT));

    BasicKycResult result = smile.basicKyc().verifySync(goldenBasicKyc().build());

    List<TestPart> parts = takeBasicKycRequest("/v3/basic_kyc/sync", "basic_kyc");
    assertGoldenBasicKycParts(parts);
    assertFalse(MultipartParser.has(parts, "user_id"));
    assertNull(result.getJobId(), "no SmileID-Job-ID header, so no job id");
    assertEquals("attention", result.getStatus());
    assertEquals("Verification completed: partial match.", result.getMessage());
    assertEquals("no_comparable_fields", result.getReason());
    assertEquals("2026-03-10T12:00:00.000Z", result.getCreatedAt());
    assertEquals("2026-03-10T12:00:04.000Z", result.getCompletedAt());
    assertEquals("basic_kyc", result.getProduct());
    assertEquals("ORD-12345", result.getPartnerParams().get("order_id"));
    BasicKycResult.MatchResults m = result.getMatchResults();
    assertEquals("partial_match", m.getOverall());
    assertEquals("transposed", m.getNames());
    assertEquals("exact_match", m.getFirstName());
    assertEquals("no_match", m.getLastName());
    assertEquals("not_provided", m.getOtherNames());
    assertEquals("exact_match", m.getDateOfBirth());
    assertEquals("exact_match", m.getGender());
    assertEquals("partial_match", m.getPhoneNumber());
    assertEquals("not_provided", m.getSecondaryIdNumber());
    BasicKycResult.UserProvidedInfo info = result.getUserProvidedInfo();
    assertEquals("John", info.getGivenNames());
    assertEquals("Doe", info.getLastName());
    assertEquals("john@example.com", info.getEmail());
    assertNull(info.getPhoneNumber());
    assertEquals("12345678901", info.getIdNumber());
    assertEquals(Boolean.TRUE, result.getConsent().get("granted"));
    assertEquals("low", result.getAntifraud().get("fraud_risk_level"));
    assertEquals("203.0.113.1", result.getDeviceSignals().get("ip"));
    assertEquals("https://receipts.example.com/r", result.getKycReceipt());
  }

  @Test
  void basicKycOptionalFieldsAreSerializedWhenPresent() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    Map<String, String> partnerParams = new LinkedHashMap<>();
    partnerParams.put("order_id", "ORD-12345");
    smile
        .basicKyc()
        .verify(
            goldenBasicKyc()
                .idType("BANK_ACCOUNT")
                .bankCode("044")
                .operator("MTN")
                .callbackUrl("https://app.example.com/cb")
                .partnerParams(partnerParams)
                .metadata(Arrays.asList(new MetadataEntry("source", "sdk-test")))
                .build());

    List<TestPart> parts = takeBasicKycRequest("/v3/basic_kyc", "basic_kyc");
    assertEquals("BANK_ACCOUNT", MultipartParser.single(parts, "id_type").body);
    assertEquals("044", MultipartParser.single(parts, "bank_code").body);
    assertEquals("MTN", MultipartParser.single(parts, "operator").body);
    assertEquals("https://app.example.com/cb", MultipartParser.single(parts, "callback_url").body);
    assertEquals(
        "{\"order_id\":\"ORD-12345\"}", MultipartParser.single(parts, "partner_params").body);
    assertEquals(
        "[{\"name\":\"source\",\"value\":\"sdk-test\"}]",
        MultipartParser.single(parts, "metadata").body);
  }

  @Test
  void basicKycRequiresEmailOrPhoneBeforeSending() {
    BasicKycParams noContact =
        goldenBasicKyc()
            .userDetails(UserDetails.builder().givenNames("John").lastName("Doe").build())
            .build();
    assertThrows(ValidationException.class, () -> smile.basicKyc().verify(noContact));
    assertThrows(ValidationException.class, () -> smile.basicKyc().verifySync(noContact));
    assertEquals(0, server.getRequestCount());
  }

  @Test
  void basicKycSyncIsNeverRetriedAndSurfacesA500() throws Exception {
    // RetryPolicy retries a 500 on idempotent calls, so a second request here would be a retry.
    smile.transport().setSleeper(millis -> {});
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            500, "{\"status\":\"Internal Server Error\",\"message\":\"Lookup failed.\"}"));
    server.enqueue(TestSupport.json(200, BASIC_KYC_RESULT));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.basicKyc().verifySync(goldenBasicKyc().build()));

    assertEquals(500, e.getStatusCode());
    assertEquals("Lookup failed.", e.getMessage());
    assertEquals("/v3/token", server.takeRequest().getPath());
    assertEquals("/v3/basic_kyc/sync", server.takeRequest().getPath());
    // Exactly one sync request: the token fetch plus the single sync call.
    assertEquals(2, server.getRequestCount());
  }

  @Test
  void basicKycSyncReturnsTheJobIdFromTheResponseHeader() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(200, BASIC_KYC_RESULT).setHeader("SmileID-Job-ID", JOB_ID));

    BasicKycResult result = smile.basicKyc().verifySync(goldenBasicKyc().build());

    assertEquals(JOB_ID, result.getJobId());
    assertEquals("attention", result.getStatus());
  }

  @Test
  void syncJobIdHeaderWinsOverAJobIdInTheBody() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(200, "{\"status\":\"clear\",\"job_id\":\"job_from_body\"}")
            .setHeader("SmileID-Job-ID", JOB_ID));

    BasicKycResult result = smile.basicKyc().verifySync(goldenBasicKyc().build());

    assertEquals(JOB_ID, result.getJobId());
  }

  @Test
  void basicKycSync408CarriesTheJobIdAndIsNotRetried() throws Exception {
    // A second response is queued so that a retry would succeed and show up in the count.
    smile.transport().setSleeper(millis -> {});
    enqueueToken();
    server.enqueue(
        TestSupport.json(
                408, "{\"status\":\"Request Timeout\",\"message\":\"The ID authority timed out.\"}")
            .setHeader("SmileID-Job-ID", JOB_ID));
    server.enqueue(TestSupport.json(200, BASIC_KYC_RESULT));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.basicKyc().verifySync(goldenBasicKyc().build()));

    assertEquals(408, e.getStatusCode());
    assertEquals(JOB_ID, e.getJobId());
    assertEquals(2, server.getRequestCount());
  }

  @Test
  void basicKycSync424CarriesTheJobIdAndIsNotRetried() throws Exception {
    smile.transport().setSleeper(millis -> {});
    enqueueToken();
    server.enqueue(
        TestSupport.json(
                424, "{\"status\":\"Failed Dependency\",\"message\":\"ID authority unavailable.\"}")
            .setHeader("SmileID-Job-ID", JOB_ID));
    server.enqueue(TestSupport.json(200, BASIC_KYC_RESULT));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.basicKyc().verifySync(goldenBasicKyc().build()));

    assertEquals(424, e.getStatusCode());
    assertEquals(JOB_ID, e.getJobId());
    assertEquals(2, server.getRequestCount());
  }

  @Test
  void basicKycSyncJobIdHeaderIsReadCaseInsensitively() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(408, "{\"status\":\"Request Timeout\",\"message\":\"slow\"}")
            .setHeader("smileid-job-id", JOB_ID));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.basicKyc().verifySync(goldenBasicKyc().build()));

    assertEquals(JOB_ID, e.getJobId());
  }

  @Test
  void aBlankJobIdHeaderOnAnErrorIsTreatedAsAbsent() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(408, "{\"status\":\"Request Timeout\",\"message\":\"slow\"}")
            .setHeader("SmileID-Job-ID", "   "));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.basicKyc().verifySync(goldenBasicKyc().build()));

    assertNull(e.getJobId());
  }

  @Test
  void aJobIdHeaderIsTrimmed() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(408, "{\"status\":\"Request Timeout\",\"message\":\"slow\"}")
            .setHeader("SmileID-Job-ID", " " + JOB_ID + "\t"));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.basicKyc().verifySync(goldenBasicKyc().build()));

    assertEquals(JOB_ID, e.getJobId());
  }

  @Test
  void aBlankJobIdHeaderDoesNotOverwriteAJobIdInTheSyncBody() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(200, "{\"status\":\"clear\",\"job_id\":\"job_from_body\"}")
            .setHeader("SmileID-Job-ID", " "));

    BasicKycResult result = smile.basicKyc().verifySync(goldenBasicKyc().build());

    assertEquals("job_from_body", result.getJobId());
  }

  @Test
  void basicKycSync500WithoutAJobIdHeaderHasNoJobId() throws Exception {
    // API Gateway's own 500 envelope: the job was never created, so there is no header.
    enqueueToken();
    server.enqueue(TestSupport.json(500, "{\"message\":\"Internal server error\"}"));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.basicKyc().verifySync(goldenBasicKyc().build()));

    assertEquals(500, e.getStatusCode());
    assertNull(e.getJobId());
  }

  @Test
  void basicKycSyncTimeoutIsResolvedByReadingTheStatusWithTheErrorsJobId() throws Exception {
    // The README's advice for a 408: don't resubmit; read the outcome with the job id instead.
    enqueueToken();
    server.enqueue(
        TestSupport.json(
                408, "{\"status\":\"Request Timeout\",\"message\":\"The ID authority timed out.\"}")
            .setHeader("SmileID-Job-ID", JOB_ID));
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            200,
            "{\"status\":\"error\",\"job_id\":\""
                + JOB_ID
                + "\",\"user_id\":\"user_01h8x9y2z3a4b5c6d7e8f9g0h1\","
                + "\"message\":\"The ID authority timed out.\"}"));

    JobStatus status;
    try {
      smile.basicKyc().verifySync(goldenBasicKyc().build());
      throw new AssertionError("expected the 408 to throw");
    } catch (ApiException e) {
      assertEquals(408, e.getStatusCode());
      status = smile.verifications().retrieve(e.getJobId());
    }

    assertEquals("/v3/token", server.takeRequest().getPath());
    assertEquals("/v3/basic_kyc/sync", server.takeRequest().getPath());
    assertEquals("/v3/token", server.takeRequest().getPath());
    RecordedRequest r = server.takeRequest();
    assertEquals("GET", r.getMethod());
    assertEquals("/v3/status/" + JOB_ID, r.getPath());
    assertEquals(4, server.getRequestCount(), "the sync call was not resubmitted");
    assertTrue(status.isComplete());
    assertEquals("error", status.getStatus());
    assertEquals(JOB_ID, status.getJobId());
    assertEquals("The ID authority timed out.", status.getMessage());
  }

  @Test
  void oneTimeAmlSync408CarriesTheJobId() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(408, "{\"status\":\"Request Timeout\",\"message\":\"slow\"}")
            .setHeader("SmileID-Job-ID", JOB_ID));

    ApiException e =
        assertThrows(ApiException.class, () -> smile.aml().oneTimeSync(goldenOneTime().build()));

    assertEquals(408, e.getStatusCode());
    assertEquals(JOB_ID, e.getJobId());
  }

  @Test
  void basicKycSyncNeverSendsTheDefaultCallbackUrl() throws Exception {
    SmileID withDefault =
        TestSupport.clientBuilder(server)
            .defaultCallbackUrl("https://app.example.com/default")
            .build();
    enqueueToken();
    server.enqueue(TestSupport.json(200, BASIC_KYC_RESULT));

    withDefault.basicKyc().verifySync(goldenBasicKyc().build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertFalse(MultipartParser.has(parts, "callback_url"));
  }

  @Test
  void basicKycSyncSendsACallbackUrlSetOnTheParams() throws Exception {
    SmileID withDefault =
        TestSupport.clientBuilder(server)
            .defaultCallbackUrl("https://app.example.com/default")
            .build();
    enqueueToken();
    server.enqueue(TestSupport.json(200, BASIC_KYC_RESULT));

    withDefault
        .basicKyc()
        .verifySync(goldenBasicKyc().callbackUrl("https://app.example.com/from-params").build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals(
        "https://app.example.com/from-params", MultipartParser.single(parts, "callback_url").body);
  }

  @Test
  void basicKycSyncRejectsANonHttpsCallbackUrlBeforeSending() {
    assertThrows(
        ValidationException.class,
        () ->
            smile
                .basicKyc()
                .verifySync(goldenBasicKyc().callbackUrl("http://app.example.com/cb").build()));
    assertEquals(0, server.getRequestCount());
  }

  @Test
  void basicKycErrorResultParsesWithNullFields() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            200,
            "{\"status\":\"error\",\"message\":\"Unable to verify ID.\","
                + "\"created_at\":\"2026-03-10T12:00:00.000Z\",\"product\":\"basic_kyc\","
                + "\"match_results\":null,\"reason\":null,\"partner_params\":null,"
                + "\"antifraud\":null,\"kyc_receipt\":null}"));

    BasicKycResult result = smile.basicKyc().verifySync(goldenBasicKyc().build());

    assertEquals("error", result.getStatus());
    assertEquals("Unable to verify ID.", result.getMessage());
    assertNull(result.getMatchResults());
    assertNull(result.getReason());
    assertNull(result.getPartnerParams());
    assertNull(result.getAntifraud());
    assertNull(result.getDeviceSignals());
    assertNull(result.getKycReceipt());
    assertNull(result.getCompletedAt());
  }

  // ---------------------------------------------------------------- enhanced_kyc/sync

  private static final String USER_ID = "user_01h8x9y2z3a4b5c6d7e8f9g0h1";

  // The Amberford persona (submitEnhancedKycSync/amberford in smileid-sdk-fixtures), with the spec
  // example's job, user and receipt fields and two fields the spec leaves untyped.
  private static final String ENHANCED_KYC_RESULT =
      "{\"job_id\":\"job_from_body\",\"user_id\":\"user_from_body\","
          + "\"status\":\"attention\",\"reason\":\"medium_risk\","
          + "\"message\":\"Verification successful\","
          + "\"kyc_receipt\":\"https://portal.usesmileid.com/api/v3/001/job_result_summary/"
          + JOB_ID
          + "/generate_v3_pdf/live?token=REDACTED\","
          + "\"product\":\"enhanced_kyc\",\"partner_params\":{\"order_id\":\"ORD-12345\"}}";

  private static EnhancedKycParams.Builder goldenEnhancedKyc() {
    return EnhancedKycParams.builder()
        .country("NG")
        .idType("NIN")
        .idNumber("12345678901")
        .userDetails(johnWithEmail())
        .consent(goldenConsent());
  }

  @Test
  void enhancedKycVerifySyncMatchesTheGoldenRequestAndParsesTheResult() throws Exception {
    enqueueToken();
    // Header names arrive lower-cased through some proxies; the lookup ignores case.
    server.enqueue(
        TestSupport.json(200, ENHANCED_KYC_RESULT)
            .setHeader("smileid-job-id", JOB_ID)
            .setHeader("user-id", USER_ID)
            .setHeader("response-signature", "c2lnbmF0dXJl")
            .setHeader("response-timestamp", "2026-03-10T12:00:04.000Z"));

    EnhancedKycResult result =
        smile.enhancedKyc().verifySync(goldenEnhancedKyc().userId(USER_ID).build());

    RecordedRequest token = server.takeRequest();
    assertEquals("/v3/token", token.getPath());
    List<TestPart> claims = MultipartParser.parse(token);
    assertEquals("enhanced_kyc", MultipartParser.single(claims, "product").body);
    assertEquals(USER_ID, MultipartParser.single(claims, "user_id").body);
    RecordedRequest r = server.takeRequest();
    assertEquals("POST", r.getMethod());
    assertEquals("/v3/enhanced_kyc/sync", r.getPath());
    assertNull(r.getHeader("User-ID"), "user_id is a body field, not a header");
    assertNotNull(r.getHeader("SmileID-Token"));
    assertNull(r.getHeader("SmileID-Partner-ID"), "no Partner-ID header on enhanced_kyc/sync");
    assertTrue(r.getHeader("Content-Type").startsWith("multipart/form-data"));
    List<TestPart> parts = MultipartParser.parse(r);
    assertEquals(USER_ID, MultipartParser.single(parts, "user_id").body);
    // Same body as Basic KYC and async Enhanced KYC: the request model is shared.
    assertGoldenBasicKycParts(parts);
    assertEquals(6, parts.size(), "the five required parts and user_id are sent");

    assertEquals(JOB_ID, result.getJobId(), "the SmileID-Job-ID header wins over the body");
    assertEquals(USER_ID, result.getUserId(), "the User-ID header wins over the body");
    assertEquals("c2lnbmF0dXJl", result.getResponseSignature());
    assertEquals("2026-03-10T12:00:04.000Z", result.getResponseTimestamp());
    assertEquals("attention", result.getStatus());
    assertEquals("medium_risk", result.getReason());
    assertEquals("Verification successful", result.getMessage());
    assertEquals(
        "https://portal.usesmileid.com/api/v3/001/job_result_summary/"
            + JOB_ID
            + "/generate_v3_pdf/live?token=REDACTED",
        result.getKycReceipt());
    assertEquals("enhanced_kyc", result.getProduct());
    assertEquals(Collections.singletonMap("order_id", "ORD-12345"), result.getPartnerParams());
    Map<String, Object> more = result.getAdditionalProperties();
    assertTrue(more.isEmpty(), "typed fields are not repeated: " + more);
    assertThrows(UnsupportedOperationException.class, () -> more.put("x", "y"));
    assertThrows(
        UnsupportedOperationException.class, () -> result.getPartnerParams().put("x", "y"));
  }

  @Test
  void enhancedKycSyncFallsBackToTheBodyAndHasNoSignatureWithoutTheHeaders() throws Exception {
    enqueueToken();
    // A blank User-ID header counts as absent. Signature fields in the body are not headers.
    server.enqueue(
        TestSupport.json(
                200,
                ENHANCED_KYC_RESULT.replace(
                    "}}",
                    "},\"response_signature\":\"from_body\","
                        + "\"response_timestamp\":\"from_body\"}"))
            .setHeader("User-ID", " "));

    EnhancedKycResult result = smile.enhancedKyc().verifySync(goldenEnhancedKyc().build());

    assertEquals("job_from_body", result.getJobId());
    assertEquals("user_from_body", result.getUserId());
    assertNull(result.getResponseSignature());
    assertNull(result.getResponseTimestamp());
    assertEquals(0, result.getAdditionalProperties().size());
  }

  @Test
  void enhancedKycSyncIdsAreNullWhenNeitherHeaderNorBodyHasThem() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(200, "{\"status\":\"clear\"}"));

    EnhancedKycResult result = smile.enhancedKyc().verifySync(goldenEnhancedKyc().build());

    assertNull(result.getJobId());
    assertNull(result.getUserId());
    assertNull(result.getResponseSignature());
    assertNull(result.getResponseTimestamp());
  }

  @ParameterizedTest
  @ValueSource(ints = {408, 424, 500})
  void enhancedKycSyncIsNeverRetriedOn408Or424Or500AndCarriesTheJobId(int code) throws Exception {
    // RetryPolicy retries these statuses on idempotent calls, so a second sync request here would
    // be a retry. A success is queued behind the failure so that a retry would show up.
    smile.transport().setSleeper(millis -> {});
    enqueueToken();
    server.enqueue(
        TestSupport.json(code, "{\"status\":\"error\",\"message\":\"Not completed.\"}")
            .setHeader("SmileID-Job-ID", JOB_ID));
    server.enqueue(TestSupport.json(200, ENHANCED_KYC_RESULT));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.enhancedKyc().verifySync(goldenEnhancedKyc().build()));

    assertEquals(code, e.getStatusCode());
    assertEquals("Not completed.", e.getMessage());
    assertEquals(JOB_ID, e.getJobId());
    assertEquals("/v3/token", server.takeRequest().getPath());
    assertEquals("/v3/enhanced_kyc/sync", server.takeRequest().getPath());
    assertEquals(2, server.getRequestCount(), "the sync call was retried");
  }

  @Test
  void enhancedKycSync500WithoutAJobIdHeaderHasNoJobId() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(500, "{\"message\":\"Internal server error\"}"));

    ApiException e =
        assertThrows(
            ApiException.class, () -> smile.enhancedKyc().verifySync(goldenEnhancedKyc().build()));

    assertEquals(500, e.getStatusCode());
    assertNull(e.getJobId());
  }

  @Test
  void enhancedKycSyncTimeoutIsResolvedByReadingTheStatusWithTheErrorsJobId() throws Exception {
    // The README's advice for a 408: don't resubmit; read the outcome with the job id instead.
    enqueueToken();
    server.enqueue(
        TestSupport.json(
                408, "{\"status\":\"Request Timeout\",\"message\":\"The ID authority timed out.\"}")
            .setHeader("SmileID-Job-ID", JOB_ID));
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            200,
            "{\"status\":\"attention\",\"job_id\":\""
                + JOB_ID
                + "\",\"user_id\":\""
                + USER_ID
                + "\",\"message\":\"Job completed\","
                + "\"created_at\":\"2026-03-10T12:00:09.000Z\"}"));

    JobStatus status;
    try {
      smile.enhancedKyc().verifySync(goldenEnhancedKyc().build());
      throw new AssertionError("expected the 408 to throw");
    } catch (ApiException e) {
      assertEquals(408, e.getStatusCode());
      status = smile.verifications().retrieve(e.getJobId());
    }

    assertEquals("/v3/token", server.takeRequest().getPath());
    assertEquals("/v3/enhanced_kyc/sync", server.takeRequest().getPath());
    assertEquals("/v3/token", server.takeRequest().getPath());
    RecordedRequest r = server.takeRequest();
    assertEquals("GET", r.getMethod());
    assertEquals("/v3/status/" + JOB_ID, r.getPath());
    assertEquals(4, server.getRequestCount(), "the sync call was not resubmitted");
    assertTrue(status.isComplete());
    assertEquals("attention", status.getStatus());
    assertEquals(JOB_ID, status.getJobId());
    assertEquals(USER_ID, status.getUserId());
    assertEquals("Job completed", status.getMessage());
  }

  @Test
  void enhancedKycSyncNeverSendsTheDefaultCallbackUrl() throws Exception {
    SmileID withDefault =
        TestSupport.clientBuilder(server)
            .defaultCallbackUrl("https://app.example.com/default")
            .build();
    enqueueToken();
    server.enqueue(TestSupport.json(200, ENHANCED_KYC_RESULT));

    withDefault.enhancedKyc().verifySync(goldenEnhancedKyc().build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertFalse(MultipartParser.has(parts, "callback_url"));
  }

  @Test
  void enhancedKycSyncSendsOptionalFieldsAndACallbackUrlSetOnTheParams() throws Exception {
    SmileID withDefault =
        TestSupport.clientBuilder(server)
            .defaultCallbackUrl("https://app.example.com/default")
            .build();
    enqueueToken();
    server.enqueue(TestSupport.json(200, ENHANCED_KYC_RESULT));

    Map<String, String> partnerParams = new LinkedHashMap<>();
    partnerParams.put("order_id", "ORD-12345");
    withDefault
        .enhancedKyc()
        .verifySync(
            goldenEnhancedKyc()
                .idType("BANK_ACCOUNT")
                .bankCode("044")
                .operator("MTN")
                .callbackUrl("https://app.example.com/from-params")
                .partnerParams(partnerParams)
                .metadata(Arrays.asList(new MetadataEntry("source", "sdk-test")))
                .build());

    server.takeRequest();
    List<TestPart> parts = MultipartParser.parse(server.takeRequest());
    assertEquals("BANK_ACCOUNT", MultipartParser.single(parts, "id_type").body);
    assertEquals("044", MultipartParser.single(parts, "bank_code").body);
    assertEquals("MTN", MultipartParser.single(parts, "operator").body);
    assertEquals(
        "https://app.example.com/from-params", MultipartParser.single(parts, "callback_url").body);
    assertEquals(
        "{\"order_id\":\"ORD-12345\"}", MultipartParser.single(parts, "partner_params").body);
    assertEquals(
        "[{\"name\":\"source\",\"value\":\"sdk-test\"}]",
        MultipartParser.single(parts, "metadata").body);
  }

  @Test
  void enhancedKycSyncRejectsInvalidParamsBeforeSending() {
    assertThrows(
        ValidationException.class,
        () ->
            smile
                .enhancedKyc()
                .verifySync(goldenEnhancedKyc().callbackUrl("http://app.example.com/cb").build()));
    assertThrows(
        ValidationException.class,
        () ->
            smile
                .enhancedKyc()
                .verifySync(
                    goldenEnhancedKyc()
                        .userDetails(
                            UserDetails.builder().givenNames("John").lastName("Doe").build())
                        .build()));
    assertEquals(0, server.getRequestCount());
  }

  @Test
  void enhancedKycSyncParsesTheFullSpecResultIntoTypedModels() throws Exception {
    enqueueToken();
    String body =
        "{\"status\":\"clear\",\"message\":\"Verified\",\"reason\":null,"
            + "\"created_at\":\"2026-03-10T12:00:00.000Z\","
            + "\"completed_at\":\"2026-03-10T12:00:04.000Z\",\"product\":\"enhanced_kyc\","
            + "\"partner_params\":null,\"id_fields\":"
            + "{\"first_name\":\"v_first_name\",\"other_names\":\"v_other_names\",\"last_name\""
            + ":\"v_last_name\",\"full_name\":\"v_full_name\",\"id_number\":\"v_id_number\",\"d"
            + "ate_of_birth\":\"v_date_of_birth\",\"gender\":\"v_gender\",\"issuance_date\":\"v"
            + "_issuance_date\",\"is_deceased\":false,\"expiration_date\":\"v_expiration_date\""
            + ",\"photo_url\":\"v_photo_url\",\"phone_number\":\"v_phone_number\",\"phone_numbe"
            + "r_2\":\"v_phone_number_2\",\"document_link\":\"v_document_link\",\"address_unpar"
            + "sed\":\"v_address_unparsed\",\"secondary_id_number\":\"v_secondary_id_number\",\""
            + "nationality\":\"v_nationality\",\"country_of_birth\":\"v_country_of_birth\",\"pl"
            + "ace_of_birth\":\"v_place_of_birth\",\"place_of_issuance\":\"v_place_of_issuance\""
            + ",\"occupation\":\"v_occupation\",\"email\":\"v_email\",\"title\":\"v_title\",\"d"
            + "ate_of_death\":\"v_date_of_death\",\"id_status\":\"v_id_status\",\"region_of_ori"
            + "gin\":\"v_region_of_origin\",\"local_area_of_origin\":\"v_local_area_of_origin\""
            + ",\"marital_status\":null,\"address\":{\"address_line_1\":\"a_address_line_1\",\""
            + "address_line_2\":\"a_address_line_2\",\"locality\":\"a_locality\",\"sub_admin_ar"
            + "ea\":\"a_sub_admin_area\",\"main_admin_area\":\"a_main_admin_area\",\"postal_cod"
            + "e\":\"a_postal_code\",\"country\":\"a_country\"}}"
            + ",\"user_provided_info\":{\"given_names\":\"John\",\"last_name\":\"Doe\","
            + "\"email\":\"john@example.com\",\"phone_number\":\"+2348012345678\","
            + "\"id_number\":\"00000000000\"},"
            + "\"consent\":{\"consent_given\":true},"
            + "\"antifraud\":{\"score\":0.1},\"kyc_receipt\":null,\"future_field\":\"kept\"}";
    server.enqueue(TestSupport.json(200, body));

    EnhancedKycResult result = smile.enhancedKyc().verifySync(goldenEnhancedKyc().build());

    assertEquals("clear", result.getStatus());
    assertNull(result.getReason());
    assertEquals("2026-03-10T12:00:00.000Z", result.getCreatedAt());
    assertEquals("2026-03-10T12:00:04.000Z", result.getCompletedAt());
    assertEquals("enhanced_kyc", result.getProduct());
    assertNull(result.getPartnerParams());
    assertEquals(Collections.singletonMap("consent_given", true), result.getConsent());
    assertEquals(Collections.singletonMap("score", 0.1), result.getAntifraud());
    assertThrows(UnsupportedOperationException.class, () -> result.getConsent().put("x", "y"));
    assertThrows(UnsupportedOperationException.class, () -> result.getAntifraud().put("x", "y"));
    EnhancedKycUserProvidedInfo info = result.getUserProvidedInfo();
    assertEquals("John", info.getGivenNames());
    assertEquals("Doe", info.getLastName());
    assertEquals("john@example.com", info.getEmail());
    assertEquals("+2348012345678", info.getPhoneNumber());
    assertEquals("00000000000", info.getIdNumber());
    EnhancedKycIdFields ids = result.getIdFields();
    assertEquals("v_first_name", ids.getFirstName());
    assertEquals("v_other_names", ids.getOtherNames());
    assertEquals("v_last_name", ids.getLastName());
    assertEquals("v_full_name", ids.getFullName());
    assertEquals("v_id_number", ids.getIdNumber());
    assertEquals("v_date_of_birth", ids.getDateOfBirth());
    assertEquals("v_gender", ids.getGender());
    assertEquals("v_issuance_date", ids.getIssuanceDate());
    assertEquals(Boolean.FALSE, ids.getIsDeceased());
    assertEquals("v_expiration_date", ids.getExpirationDate());
    assertEquals("v_photo_url", ids.getPhotoUrl());
    assertEquals("v_phone_number", ids.getPhoneNumber());
    assertEquals("v_phone_number_2", ids.getPhoneNumber2());
    assertEquals("v_document_link", ids.getDocumentLink());
    assertEquals("v_address_unparsed", ids.getAddressUnparsed());
    assertEquals("v_secondary_id_number", ids.getSecondaryIdNumber());
    assertEquals("v_nationality", ids.getNationality());
    assertEquals("v_country_of_birth", ids.getCountryOfBirth());
    assertEquals("v_place_of_birth", ids.getPlaceOfBirth());
    assertEquals("v_place_of_issuance", ids.getPlaceOfIssuance());
    assertEquals("v_occupation", ids.getOccupation());
    assertEquals("v_email", ids.getEmail());
    assertEquals("v_title", ids.getTitle());
    assertEquals("v_date_of_death", ids.getDateOfDeath());
    assertEquals("v_id_status", ids.getIdStatus());
    assertEquals("v_region_of_origin", ids.getRegionOfOrigin());
    assertEquals("v_local_area_of_origin", ids.getLocalAreaOfOrigin());
    assertNull(ids.getMaritalStatus());
    assertEquals("a_address_line_1", ids.getAddress().getAddressLine1());
    assertEquals("a_address_line_2", ids.getAddress().getAddressLine2());
    assertEquals("a_locality", ids.getAddress().getLocality());
    assertEquals("a_sub_admin_area", ids.getAddress().getSubAdminArea());
    assertEquals("a_main_admin_area", ids.getAddress().getMainAdminArea());
    assertEquals("a_postal_code", ids.getAddress().getPostalCode());
    assertEquals("a_country", ids.getAddress().getCountry());
    assertEquals(
        Collections.singletonMap("future_field", "kept"), result.getAdditionalProperties());
  }

  @Test
  void aRequestBuiltWithTheLegacyHeaderOptionsStillSendsThem() throws Exception {
    enqueueToken();
    server.enqueue(TestSupport.json(202, ACCEPTED_LOWER));

    smile
        .transport()
        .execute(
            ApiRequest.builder()
                .method("GET")
                .path("/v3/services/bank_codes")
                .authenticated(true)
                .partnerIdHeader(true)
                .userIdHeader("user_legacy")
                .build(),
            AcceptedResponse.class);

    server.takeRequest();
    RecordedRequest r = server.takeRequest();
    assertEquals(TestSupport.PARTNER_ID, r.getHeader("SmileID-Partner-ID"));
    assertEquals("user_legacy", r.getHeader("User-ID"));
  }

  @Test
  void enhancedKycErrorResultParsesWithNullFields() throws Exception {
    enqueueToken();
    server.enqueue(
        TestSupport.json(
            200,
            "{\"status\":\"error\",\"reason\":\"service_unavailable\","
                + "\"message\":\"Error: external service unavailable\",\"kyc_receipt\":null}"));

    EnhancedKycResult result = smile.enhancedKyc().verifySync(goldenEnhancedKyc().build());

    assertNull(result.getJobId());
    assertNull(result.getUserId());
    assertEquals("error", result.getStatus());
    assertEquals("service_unavailable", result.getReason());
    assertEquals("Error: external service unavailable", result.getMessage());
    assertNull(result.getKycReceipt());
    assertNull(result.getIdFields());
    assertNull(result.getUserProvidedInfo());
    assertNull(result.getConsent());
    assertNull(result.getAntifraud());
    assertTrue(result.getAdditionalProperties().isEmpty());
  }
}
