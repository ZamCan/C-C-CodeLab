package com.zamcan.codelab;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Network-only certificate verification. Never trusts client-side eligibility or scores. */
public final class CertificationClient {
    private CertificationClient() {}

    public static final String SERVICE_ORIGIN="https://zamcan-codelab-certification.zamcan-nexus.workers.dev";
    public static final class ServiceStatus {
        public final boolean previewOnly, authentication, exams, issuance, mobileExchange;
        private ServiceStatus(boolean p, boolean a, boolean e, boolean i, boolean mobile) {
            previewOnly=p; authentication=a; exams=e; issuance=i; mobileExchange=mobile;
        }
        static ServiceStatus parse(String response) throws org.json.JSONException {
            org.json.JSONObject json=new org.json.JSONObject(response);
            if(!"zamcan-certification".equals(json.optString("service"))) throw new org.json.JSONException("Unexpected service");
            for(String key:new String[]{"authentication","exams_enabled","credential_issuance"})
                if(!(json.opt(key) instanceof Boolean)) throw new org.json.JSONException("Invalid service state");
            return new ServiceStatus(json.optBoolean("preview_only",false),json.getBoolean("authentication"),
                    json.getBoolean("exams_enabled"),json.getBoolean("credential_issuance"),Boolean.TRUE.equals(json.opt("appwrite_exchange_enabled")));
        }
        public String summary(){
            if(previewOnly||!authentication||!exams) return "Online examination is not open yet. Offline learning and practice remain available.";
            return "The examination service reports enabled. CodeLab still requires a verified account, trusted eligibility and the approved exam flow.";
        }
    }
    public interface StatusCallback { void completed(ServiceStatus status, Exception error); }
    /** Public read-only health check, never sends learner data or provider tokens. */
    public static void serviceStatus(StatusCallback callback) {
        if(callback==null) throw new IllegalArgumentException("callback required");
        new Thread(()->{
            HttpURLConnection connection=null;
            try{
                connection=(HttpURLConnection)new URL(SERVICE_ORIGIN+"/health").openConnection();
                connection.setRequestMethod("GET");connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(8000);connection.setReadTimeout(8000);
                connection.setRequestProperty("Accept","application/json");
                if(connection.getResponseCode()!=200) throw new java.io.IOException("Service unavailable");
                java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
                try(java.io.InputStream stream=connection.getInputStream()){
                    byte[] buffer=new byte[1024];int n;
                    while((n=stream.read(buffer))!=-1){if(bytes.size()+n>8192)throw new java.io.IOException("Invalid service response");bytes.write(buffer,0,n);}
                }
                callback.completed(ServiceStatus.parse(new String(bytes.toByteArray(),StandardCharsets.UTF_8)),null);
            }catch(Exception e){callback.completed(null,e);}
            finally{if(connection!=null)connection.disconnect();}
        },"codelab-exam-health").start();
    }
    public enum LinkStatus { DISABLED, ACCOUNT_REQUIRED, NOT_MAPPED, UNAVAILABLE, LINKED }
    interface MobileTransport {
        MobileResponse exchange(String owner,String jwt) throws Exception;
        boolean revoke(String token) throws Exception;
    }
    static final class MobileResponse {
        final int code; final String body;
        MobileResponse(int code,String body){this.code=code;this.body=body;}
    }
    /** Local-only diagnostic. Grant is never persisted or returned to callers;
     * revoke immediately after testing. No exam permission is inferred.
     */
    static LinkStatus checkMobileLink(ServiceStatus status,String owner,String jwt,MobileTransport transport){
        if(status==null||!status.mobileExchange||!status.authentication)return LinkStatus.DISABLED;
        if(owner==null||!owner.matches("[A-Za-z0-9_-]{1,36}")||jwt==null||jwt.length()>8192||
                !jwt.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"))return LinkStatus.ACCOUNT_REQUIRED;
        String token=null;
        LinkStatus result=LinkStatus.UNAVAILABLE;
        try{
            MobileResponse response=transport.exchange(owner,jwt);
            if(response.code==403)return LinkStatus.NOT_MAPPED;
            if(response.code!=200)return LinkStatus.UNAVAILABLE;
            org.json.JSONObject json=new org.json.JSONObject(response.body);
            Object raw=json.opt("access_token");
            if(!(raw instanceof String)||!((String)raw).matches("[A-Za-z0-9_-]{43}"))return LinkStatus.UNAVAILABLE;
            token=(String)raw;
            if("Bearer".equals(json.opt("token_type"))&&owner.equals(json.opt("subject"))&&
                    json.opt("expires_in") instanceof Integer&&json.getInt("expires_in")==600)
                result=LinkStatus.LINKED;
        }catch(Exception ignored){result=LinkStatus.UNAVAILABLE;}
        finally{
            if(token!=null)try{if(!transport.revoke(token))result=LinkStatus.UNAVAILABLE;}
            catch(Exception ignored){result=LinkStatus.UNAVAILABLE;}
        }
        return result;
    }
    private static MobileResponse post(String fixedPath,String bearer,String owner,boolean readBody) throws Exception{
        HttpURLConnection connection=(HttpURLConnection)new URL(SERVICE_ORIGIN+fixedPath).openConnection();
        try{
            connection.setRequestMethod("POST");connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(8000);connection.setReadTimeout(8000);
            connection.setRequestProperty("Accept","application/json");
            connection.setRequestProperty("Authorization","Bearer "+bearer);
            if(owner!=null)connection.setRequestProperty("X-Expected-Appwrite-Subject",owner);
            connection.setRequestProperty("Content-Type","application/json");
            connection.setDoOutput(true);connection.setFixedLengthStreamingMode(2);
            try(java.io.OutputStream out=connection.getOutputStream()){out.write(new byte[]{'{','}'});}
            int code=connection.getResponseCode();
            if(!readBody||code!=200)return new MobileResponse(code,"");
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            try(java.io.InputStream stream=connection.getInputStream()){
                byte[] buffer=new byte[1024];int n;
                while((n=stream.read(buffer))!=-1){
                    if(bytes.size()+n>8192)throw new java.io.IOException("Invalid service response");
                    bytes.write(buffer,0,n);
                }
            }
            return new MobileResponse(code,new String(bytes.toByteArray(),StandardCharsets.UTF_8));
        }finally{connection.disconnect();}
    }
    interface LinkCallback { void completed(LinkStatus status); }
    static void checkMobileLink(ServiceStatus state,String owner,String jwt,LinkCallback callback){
        new Thread(()->callback.completed(checkMobileLink(state,owner,jwt,new MobileTransport(){
            public MobileResponse exchange(String expected,String providerJwt)throws Exception{
                return post("/v1/mobile/appwrite/exchange",providerJwt,expected,true);
            }
            public boolean revoke(String token)throws Exception{
                return post("/v1/auth/logout",token,null,false).code==200;
            }
        })),"codelab-certification-link").start();
    }
    public interface Callback { void completed(int httpStatus, String response, Exception error); }
    public static void verify(String baseUrl, String certificateId, Callback callback) {
        if (callback == null) throw new IllegalArgumentException("callback required");
        if (baseUrl == null || !baseUrl.matches("https://[A-Za-z0-9.-]+")) {
            callback.completed(0, null, new IllegalArgumentException("Verified HTTPS API base URL required")); return;
        }
        if (certificateId == null || !certificateId.matches("[A-Za-z0-9_-]{1,100}")) {
            callback.completed(0, null, new IllegalArgumentException("Invalid certificate ID")); return;
        }
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(baseUrl + "/v1/credentials/" + certificateId + "/status");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestProperty("Accept", "application/json");
                int status = connection.getResponseCode();
                java.io.InputStream stream = status < 400 ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder result = new StringBuilder();
                if (stream != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line; while ((line = reader.readLine()) != null && result.length() < 65536) result.append(line);
                }
                callback.completed(status, result.toString(), null);
            } catch (Exception error) { callback.completed(0, null, error); }
            finally { if (connection != null) connection.disconnect(); }
        }, "codelab-certificate-verify").start();
    }
}
