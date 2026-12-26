package com.zamcan.codelab;
import org.junit.Test;
import static org.junit.Assert.*;
public final class CertificationStatusTest {
 @Test public void previewDoesNotAdvertiseOpenExam() throws Exception {
  CertificationClient.ServiceStatus result=CertificationClient.ServiceStatus.parse("{\"service\":\"zamcan-certification\",\"preview_only\":true,\"authentication\":false,\"exams_enabled\":false,\"credential_issuance\":false}");
  assertTrue(result.previewOnly);assertFalse(result.exams);assertFalse(result.authentication);assertFalse(result.issuance);assertTrue(result.summary().contains("not open"));
 }
 @Test(expected=org.json.JSONException.class) public void rejectsMalformedResponse() throws Exception {
  CertificationClient.ServiceStatus.parse("{\"service\":\"zamcan-certification\",\"authentication\":\"true\",\"exams_enabled\":true,\"credential_issuance\":true}");
 }
 @Test public void enabledFlagsAloneDoNotClaimEligibility() throws Exception {
  CertificationClient.ServiceStatus result=CertificationClient.ServiceStatus.parse("{\"service\":\"zamcan-certification\",\"authentication\":true,\"exams_enabled\":true,\"credential_issuance\":false}");
  assertTrue(result.summary().contains("trusted eligibility"));
 }
}
