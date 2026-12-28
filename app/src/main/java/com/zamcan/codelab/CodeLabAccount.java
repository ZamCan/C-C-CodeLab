package com.zamcan.codelab;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import io.appwrite.Client;
import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.exceptions.AppwriteException;
import io.appwrite.models.User;
import io.appwrite.services.Account;

/**
 * Appwrite session boundary.
 *
 * <p>The only accepted identity evidence is a successful {@link Account#get} response from the
 * configured project. Preferences, OAuth redirect parameters and cached user IDs are never
 * trusted to authorize cloud access.</p>
 */
public final class CodeLabAccount {
    static final String ENDPOINT = "https://fra.cloud.appwrite.io/v1";
    static final String PROJECT = "codelab-zamcan";
    private static volatile CodeLabAccount instance;
    private final Account account;
    private final Client client;
    private final ConnectivityManager connectivity;

    public CodeLabAccount(Context context) {
        connectivity = context.getApplicationContext().getSystemService(ConnectivityManager.class);
        // Appwrite 23.1.0 exposes both the Kotlin endpoint property setter (void) and a
        // fluent setEndpoint(String): Client. Java cannot disambiguate those overloads, so
        // the endpoint is configured through the documented constructor instead.
        client = new Client(context.getApplicationContext(), ENDPOINT, null, false);
        client.setProject(PROJECT);
        account = new Account(client);
    }

    public static CodeLabAccount shared(Context context) {
        if (instance == null) synchronized (CodeLabAccount.class) {
            if (instance == null) instance = new CodeLabAccount(context);
        }
        return instance;
    }

    public Account service() { return account; }

    public Client client() { return client; }

    public interface Result {
        void authenticated(String verifiedUserId);
        /** Existing sync callers only need the id; UI may use server-verified display metadata. */
        default void authenticated(String verifiedUserId,String name,String email){authenticated(verifiedUserId);}
        void unauthenticated(String reason);
        default void unavailable(String reason) { unauthenticated(reason); }
    }

    /**
     * Revalidates the real server session before any account-specific database or cloud
     * operation. 401/403 means the session is gone; transportation failures are reported as
     * {@code unavailable} so already verified offline data is preserved.
     */
    public void verify(Result callback) {
        // An offline session is still valid locally. Do not start the SDK's async
        // account lookup when the default network is absent or behind a captive portal.
        Network active = connectivity == null ? null : connectivity.getActiveNetwork();
        NetworkCapabilities network = active == null ? null : connectivity.getNetworkCapabilities(active);
        if (network == null || !network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                || !network.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
            callback.unavailable("Unable to verify session while offline");
            return;
        }
        try {
            account.get(new CoroutineCallback<>((user, error) -> {
                if (error != null) {
                    if (error instanceof AppwriteException) {
                        Integer code = ((AppwriteException) error).getCode();
                        if (code != null && (code == 401 || code == 403)) {
                            callback.unauthenticated("Session expired or revoked");
                            return;
                        }
                    }
                    callback.unavailable("Unable to verify session while offline");
                    return;
                }
                if (user == null) {
                    callback.unavailable("Empty session verification response");
                    return;
                }
                String id = ((User<?>) user).getId();
                if (id == null || !id.matches("[A-Za-z0-9_-]{1,36}")) {
                    callback.unauthenticated("Invalid authenticated user identifier");
                    return;
                }
                User<?> profile=(User<?>)user;
                callback.authenticated(id,profile.getName(),profile.getEmail());
            }));
        } catch (AppwriteException e) {
            callback.unavailable(e.getMessage());
        }
    }
    interface JwtResult { void completed(String jwt); }
    /** No cached identity: revalidate server state before obtaining a short proof token.
     * The backend independently binds the resulting JWT to the expected subject.
     */
    void issueCertificationJwt(String expected,JwtResult callback){
        verify(new Result(){
            @Override public void authenticated(String userId){
                if(!userId.equals(expected)){callback.completed(null);return;}
                try{
                    account.createJWT(new CoroutineCallback<>((value,error)->{
                        if(error!=null||!(value instanceof io.appwrite.models.Jwt)){callback.completed(null);return;}
                        callback.completed(((io.appwrite.models.Jwt)value).getJwt());
                    }));
                }catch(RuntimeException ignored){callback.completed(null);}
            }
            @Override public void unauthenticated(String reason){callback.completed(null);}
        });
    }
    /** Optional avatar for a verified current Google session. */
    public interface PhotoResult { void loaded(android.graphics.Bitmap photo); }
    private static final java.util.concurrent.Executor PHOTO_WORKER=java.util.concurrent.Executors.newSingleThreadExecutor();
    public void loadGooglePhoto(String verifiedUserId,PhotoResult callback){
        try{
            account.getSession("current",new CoroutineCallback<>((value,error)->{
                if(error!=null||!(value instanceof io.appwrite.models.Session)){callback.loaded(null);return;}
                loadPhotoFromSession(verifiedUserId,(io.appwrite.models.Session)value,true,callback);
            }));
        }catch(RuntimeException ignored){callback.loaded(null);}
    }
    private void loadPhotoFromSession(String owner,io.appwrite.models.Session session,boolean refresh,PhotoResult callback){
        if(owner==null||!owner.equals(session.getUserId())||!"google".equals(session.getProvider())
                ||session.getProviderUid()==null||session.getProviderUid().isEmpty()){callback.loaded(null);return;}
        PHOTO_WORKER.execute(()->{
            String token=session.getProviderAccessToken();
            if(token==null||token.isEmpty()){
                try{
                    account.listIdentities(new CoroutineCallback<>((value,error)->{
                        if(error!=null||!(value instanceof io.appwrite.models.IdentityList)){callback.loaded(null);return;}
                        for(io.appwrite.models.Identity identity:((io.appwrite.models.IdentityList)value).getIdentities()){
                            if(!owner.equals(identity.getUserId())||!"google".equals(identity.getProvider())
                                    ||!session.getProviderUid().equals(identity.getProviderUid()))continue;
                            PHOTO_WORKER.execute(()->callback.loaded(GoogleProfilePhoto.fetch(identity.getProviderAccessToken(),identity.getProviderUid()).bitmap));
                            return;
                        }
                        callback.loaded(null);
                    }));
                }catch(RuntimeException ignored){callback.loaded(null);}
                return;
            }
            GoogleProfilePhoto.Result result=GoogleProfilePhoto.fetch(token,session.getProviderUid());
            if(refresh&&result.expired&&session.getProviderRefreshToken()!=null&&!session.getProviderRefreshToken().isEmpty()){
                try{
                    account.updateSession(session.getId(),new CoroutineCallback<>((value,error)->{
                        if(error!=null||!(value instanceof io.appwrite.models.Session)){callback.loaded(null);return;}
                        loadPhotoFromSession(owner,(io.appwrite.models.Session)value,false,callback);
                    }));
                }catch(RuntimeException ignored){callback.loaded(null);}
                return;
            }
            callback.loaded(result.bitmap);
        });
    }
}
