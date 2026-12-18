package com.smileidentity.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.smileidentity.client.MultipartParser.TestPart;
import com.smileidentity.generated.models.AddressVerificationParams;
import com.smileidentity.generated.models.AmlMonitoringParams;
import com.smileidentity.generated.models.AuthenticationParams;
import com.smileidentity.generated.models.BasicKycParams;
import com.smileidentity.generated.models.BiometricKycParams;
import com.smileidentity.generated.models.CompareParams;
import com.smileidentity.generated.models.ComparisonImageType;
import com.smileidentity.generated.models.Consent;
import com.smileidentity.generated.models.DeviceDetailEntry;
import com.smileidentity.generated.models.DocumentVerificationParams;
import com.smileidentity.generated.models.EnhancedDocumentVerificationParams;
import com.smileidentity.generated.models.EnhancedKycParams;
import com.smileidentity.generated.models.EnhancedKycResult;
import com.smileidentity.generated.models.EnrollParams;
import com.smileidentity.generated.models.OneTimeAmlParams;
import com.smileidentity.generated.models.PhoneVerificationParams;
import com.smileidentity.generated.models.ResidencyDocumentVerificationParams;
import com.smileidentity.generated.models.UserDetails;
import com.smileidentity.helpers.BinaryInput;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The optional {@code device_details} request field and the {@code device_signals} result. */
class DeviceDetailsTest {

  private static final String ACCEPTED =
      "{\"status\":\"accepted\",\"message\":\"ok\",\"job_id\":\"job_1\",\"user_id\":\"user_1\"}";
  private static final String DEVICE_JSON = "[{\"name\":\"ip\",\"value\":\"102.89.1.10\"}]";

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

  private static List<DeviceDetailEntry> device() {
    return Arrays.asList(new DeviceDetailEntry("ip", "102.89.1.10"));
  }

  private static UserDetails user() {
    return UserDetails.builder().givenNames("John").lastName("Doe").email("j@example.com").build();
  }

  private static Consent consent() {
    return Consent.granted("2026-03-06T12:00:00.000Z", "EN", "https://example.com/privacy");
  }

  private static BinaryInput bytes(String s) {
    return BinaryInput.of(s.getBytes(StandardCharsets.UTF_8));
  }

  private static List<BinaryInput> liveness(int n) {
    List<BinaryInput> l = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      l.add(bytes("live" + i));
    }
    return l;
  }

  /** Runs one call twice: with device details (sent as JSON) and without (omitted). */
  private void check(String path, Consumer<List<DeviceDetailEntry>> call) throws Exception {
    for (boolean with : new boolean[] {true, false}) {
      server.enqueue(
          TestSupport.tokenResponse(TestSupport.jwtWithExp(Instant.now().getEpochSecond() + 3600)));
      server.enqueue(TestSupport.json(202, ACCEPTED));
      call.accept(with ? device() : null);
      server.takeRequest(); // token
      RecordedRequest r = server.takeRequest();
      assertEquals(path, r.getPath());
      assertNull(r.getHeader("SmileID-Partner-ID"));
      List<TestPart> parts = MultipartParser.parse(r);
      if (with) {
        TestPart p = MultipartParser.single(parts, "device_details");
        assertEquals("application/json", p.contentType.split(";")[0]);
        assertEquals(DEVICE_JSON, p.body);
        assertFalse(MultipartParser.has(parts, "metadata"));
      } else {
        assertFalse(MultipartParser.has(parts, "device_details"));
      }
      // A fresh client per round, so each round fetches its own token.
      smile = TestSupport.client(server);
    }
  }

  @Test
  void phoneSendsDeviceDetails() throws Exception {
    check(
        "/v3/phone",
        d ->
            smile
                .phone()
                .verify(
                    PhoneVerificationParams.builder()
                        .country("NG")
                        .phoneNumber("+2348012345678")
                        .userDetails(user())
                        .consent(consent())
                        .deviceDetails(d)
                        .build()));
  }

  @Test
  void addressSendsDeviceDetails() throws Exception {
    check(
        "/v3/address",
        d ->
            smile
                .address()
                .verify(
                    AddressVerificationParams.builder()
                        .address("1 Road")
                        .country("ZA")
                        .idNumber("9001015800085")
                        .userDetails(user())
                        .consent(consent())
                        .callbackUrl("https://example.com/cb")
                        .deviceDetails(d)
                        .build()));
  }

  @Test
  void amlSendsDeviceDetails() throws Exception {
    check(
        "/v3/aml",
        d ->
            smile
                .aml()
                .oneTime(
                    OneTimeAmlParams.builder()
                        .countries(Arrays.asList("NG"))
                        .fullName("John Doe")
                        .userDetails(user())
                        .consent(consent())
                        .callbackUrl("https://example.com/cb")
                        .deviceDetails(d)
                        .build()));
    check(
        "/v3/aml/monitoring",
        d ->
            smile
                .aml()
                .monitoring(
                    AmlMonitoringParams.builder()
                        .countries(Arrays.asList("NG"))
                        .fullName("John Doe")
                        .userDetails(user())
                        .consent(consent())
                        .callbackUrl("https://example.com/cb")
                        .deviceDetails(d)
                        .build()));
  }

  @Test
  void kycSendsDeviceDetails() throws Exception {
    check(
        "/v3/basic_kyc",
        d ->
            smile
                .basicKyc()
                .verify(
                    BasicKycParams.builder()
                        .country("NG")
                        .idType("NIN")
                        .idNumber("12345678901")
                        .userDetails(user())
                        .consent(consent())
                        .callbackUrl("https://example.com/cb")
                        .deviceDetails(d)
                        .build()));
    check(
        "/v3/enhanced_kyc",
        d ->
            smile
                .enhancedKyc()
                .verify(
                    EnhancedKycParams.builder()
                        .country("NG")
                        .idType("NIN")
                        .idNumber("12345678901")
                        .userDetails(user())
                        .consent(consent())
                        .callbackUrl("https://example.com/cb")
                        .deviceDetails(d)
                        .build()));
  }

  @Test
  void biometricSendsDeviceDetails() throws Exception {
    check(
        "/v3/registration",
        d ->
            smile
                .biometric()
                .enroll(
                    EnrollParams.builder()
                        .selfieImage(bytes("s"))
                        .livenessImages(liveness(8))
                        .userDetails(user())
                        .consent(consent())
                        .userId("u1")
                        .deviceDetails(d)
                        .build()));
    check(
        "/v3/authentication",
        d ->
            smile
                .biometric()
                .authenticate(
                    AuthenticationParams.builder()
                        .userId("u1")
                        .selfieImage(bytes("s"))
                        .livenessImages(liveness(6))
                        .userDetails(user())
                        .consent(consent())
                        .deviceDetails(d)
                        .build()));
    check(
        "/v3/compare",
        d ->
            smile
                .biometric()
                .compare(
                    CompareParams.builder()
                        .selfieImage(bytes("s"))
                        .comparisonImage(bytes("c"))
                        .comparisonImageType(ComparisonImageType.ID_PHOTO)
                        .userId("u1")
                        .userDetails(user())
                        .consent(consent())
                        .deviceDetails(d)
                        .build()));
    check(
        "/v3/biometric_kyc",
        d ->
            smile
                .biometricKyc()
                .verify(
                    BiometricKycParams.builder()
                        .selfieImage(bytes("s"))
                        .livenessImages(liveness(6))
                        .country("NG")
                        .idType("NIN")
                        .idNumber("12345678901")
                        .userDetails(user())
                        .consent(consent())
                        .userId("u1")
                        .deviceDetails(d)
                        .build()));
  }

  @Test
  void documentsSendDeviceDetails() throws Exception {
    check(
        "/v3/document_verification",
        d ->
            smile
                .documents()
                .verify(
                    DocumentVerificationParams.builder()
                        .selfieImage(bytes("s"))
                        .livenessImages(liveness(6))
                        .document(bytes("d"))
                        .country("NG")
                        .userDetails(user())
                        .consent(consent())
                        .userId("u1")
                        .deviceDetails(d)
                        .build()));
    check(
        "/v3/enhanced_document_verification",
        d ->
            smile
                .documents()
                .verifyEnhanced(
                    EnhancedDocumentVerificationParams.builder()
                        .selfieImage(bytes("s"))
                        .livenessImages(liveness(7))
                        .document(bytes("d"))
                        .country("NG")
                        .idType("PASSPORT")
                        .userDetails(user())
                        .consent(consent())
                        .deviceDetails(d)
                        .build()));
    check(
        "/v3/residency_document_verification",
        d ->
            smile
                .documents()
                .verifyResidency(
                    ResidencyDocumentVerificationParams.builder()
                        .selfieImage(bytes("s"))
                        .livenessImages(liveness(7))
                        .document(bytes("d"))
                        .visa(bytes("v"))
                        .country("ZA")
                        .userDetails(user())
                        .consent(consent())
                        .userId("u1")
                        .deviceDetails(d)
                        .build()));
  }

  @Test
  void residencyWithoutAnIdTypeKeepsTheDeviceDetailsItWasGiven() throws Exception {
    // verifyResidency copies the params when it defaults id_type; the copy must keep them.
    check(
        "/v3/residency_document_verification",
        d ->
            smile
                .documents()
                .verifyResidency(
                    ResidencyDocumentVerificationParams.builder()
                        .selfieImage(bytes("s"))
                        .livenessImages(liveness(7))
                        .document(bytes("d"))
                        .visa(bytes("v"))
                        .country("ZA")
                        .idType("")
                        .userDetails(user())
                        .consent(consent())
                        .deviceDetails(d)
                        .build()));
  }

  @Test
  void enhancedKycResultExposesDeviceSignals() throws Exception {
    String body =
        "{\"job_id\":\"job_1\",\"status\":\"clear\",\"device_signals\":{\"device_details\":"
            + "{\"ip\":\"102.89.1.10\",\"ip_information\":{\"country\":\"NG\",\"city\":null}}}}";
    server.enqueue(
        TestSupport.tokenResponse(TestSupport.jwtWithExp(Instant.now().getEpochSecond() + 3600)));
    server.enqueue(TestSupport.json(200, body));
    EnhancedKycResult result =
        smile
            .enhancedKyc()
            .verifySync(
                EnhancedKycParams.builder()
                    .country("NG")
                    .idType("NIN")
                    .idNumber("12345678901")
                    .userDetails(user())
                    .consent(consent())
                    .build());
    @SuppressWarnings("unchecked")
    Map<String, Object> dd = (Map<String, Object>) result.getDeviceSignals().get("device_details");
    assertEquals("102.89.1.10", dd.get("ip"));
    @SuppressWarnings("unchecked")
    Map<String, Object> info = (Map<String, Object>) dd.get("ip_information");
    assertEquals("NG", info.get("country"));
    assertNull(info.get("city"));
    assertFalse(result.getAdditionalProperties().containsKey("device_signals"));

    smile = TestSupport.client(server);
    server.enqueue(
        TestSupport.tokenResponse(TestSupport.jwtWithExp(Instant.now().getEpochSecond() + 3600)));
    server.enqueue(TestSupport.json(200, "{\"job_id\":\"job_2\",\"status\":\"error\"}"));
    EnhancedKycResult none =
        smile
            .enhancedKyc()
            .verifySync(
                EnhancedKycParams.builder()
                    .country("NG")
                    .idType("NIN")
                    .idNumber("12345678901")
                    .userDetails(user())
                    .consent(consent())
                    .build());
    assertNull(none.getDeviceSignals());
  }
}
