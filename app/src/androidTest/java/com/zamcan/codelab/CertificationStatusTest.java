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
 @Test public void mobileExchangeFlagExplicitAndFailClosed() throws Exception {
  String json="{\"service\":\"zamcan-certification\",\"authentication\":true,\"exams_enabled\":false,\"credential_issuance\":false";
  CertificationClient.ServiceStatus missing=CertificationClient.ServiceStatus.parse(json+"}");
  CertificationClient.ServiceStatus malformed=CertificationClient.ServiceStatus.parse(json+",\"appwrite_exchange_enabled\":\"true\"}");
  CertificationClient.ServiceStatus enabled=CertificationClient.ServiceStatus.parse(json+",\"appwrite_exchange_enabled\":true}");
  assertFalse(missing.mobileExchange);assertFalse(malformed.mobileExchange);assertTrue(enabled.mobileExchange);
  CertificationClient.MobileTransport transport=new CertificationClient.MobileTransport(){
   public CertificationClient.MobileResponse exchange(String o,String jwt){fail("Must not exchange while disabled or guest");return null;}
   public boolean revoke(String token){fail("No grant to revoke");return false;}
  };
  assertEquals(CertificationClient.LinkStatus.DISABLED,CertificationClient.checkMobileLink(missing,"owner","foo.bar.baz",transport));
  assertEquals(CertificationClient.LinkStatus.ACCOUNT_REQUIRED,CertificationClient.checkMobileLink(enabled,null,"foo.bar.baz",transport));
 }
 @Test public void diagnosticGrantBoundToOwnerAndRevokedEvenOnMismatch() throws Exception {
  CertificationClient.ServiceStatus enabled=CertificationClient.ServiceStatus.parse("{\"service\":\"zamcan-certification\",\"authentication\":true,\"exams_enabled\":false,\"credential_issuance\":false,\"appwrite_exchange_enabled\":true}");
  String token="AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
  for(boolean same:new boolean[]{true,false}){
   final boolean[] revoked={false};
   CertificationClient.MobileTransport transport=new CertificationClient.MobileTransport(){
    public CertificationClient.MobileResponse exchange(String owner,String jwt){
     assertEquals("owner",owner);assertEquals("foo.bar.baz",jwt);
     return new CertificationClient.MobileResponse(200,"{\"token_type\":\"Bearer\",\"access_token\":\""+token+"\",\"expires_in\":600,\"subject\":\""+(same?"owner":"different")+"\"}");
    }
    public boolean revoke(String actual){assertEquals(token,actual);revoked[0]=true;return true;}
   };
   assertEquals(same?CertificationClient.LinkStatus.LINKED:CertificationClient.LinkStatus.UNAVAILABLE,CertificationClient.checkMobileLink(enabled,"owner","foo.bar.baz",transport));
   assertTrue(revoked[0]);
  }
 }
}