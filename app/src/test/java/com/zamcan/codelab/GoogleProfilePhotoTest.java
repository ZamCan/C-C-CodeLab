package com.zamcan.codelab;

import java.net.URL;
import org.junit.Test;
import static org.junit.Assert.*;

/** Never forward provider credentials or trust photos hosted on unrelated origins. */
public final class GoogleProfilePhotoTest {
    @Test public void permitsOnlyTlsGoogleHostedProfileImages() throws Exception {
        assertTrue(GoogleProfilePhoto.isGooglePhotoUrl(new URL("https://lh3.googleusercontent.com/a/photo")));
        assertFalse(GoogleProfilePhoto.isGooglePhotoUrl(new URL("http://lh3.googleusercontent.com/a/photo")));
        assertFalse(GoogleProfilePhoto.isGooglePhotoUrl(new URL("https://googleusercontent.com.evil.example/a")));
        assertFalse(GoogleProfilePhoto.isGooglePhotoUrl(new URL("https://evilgoogleusercontent.com/a")));
        assertFalse(GoogleProfilePhoto.isGooglePhotoUrl(new URL("https://user@lh3.googleusercontent.com/a")));
        assertFalse(GoogleProfilePhoto.isGooglePhotoUrl(new URL("https://lh3.googleusercontent.com:444/a")));
    }
}