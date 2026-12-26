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
        public final boolean previewOnly, authentication, exams, issuance;
        private ServiceStatus(boolean p, boolean a, boolean e, boolean i) {
            previewOnly=p; authentication=a; exams=e; issuance=i;
        }
        static ServiceStatus parse(String response) throws org.json.JSONException {
            org.json.JSONObject json=new org.json.JSONObject(response);
            if(!"zamcan-certification".equals(json.optString("service"))) throw new org.json.JSONException("Unexpected service");
            for(String key:new String[]{"authentication","exams_enabled","credential_issuance"})
                if(!(json.opt(key) instanceof Boolean)) throw new org.json.JSONException("Invalid service state");
            return new ServiceStatus(json.optBoolean("preview_only",false),json.getBoolean("authentication"),
                    json.getBoolean("exams_enabled"),json.getBoolean("credential_issuance"));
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
