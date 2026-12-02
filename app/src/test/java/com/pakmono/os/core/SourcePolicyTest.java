package com.pakmono.os.core;
import org.junit.Test;
import static org.junit.Assert.*;
public class SourcePolicyTest {
    @Test public void acceptsKnownOfficialHttps() {
        assertEquals("dl.google.com",SourcePolicy.requireOfficialHttps("https://dl.google.com/rom.zip").getHost());
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsPlaintext() {
        SourcePolicy.requireOfficialHttps("http://dl.google.com/rom.zip");
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsLookalike() {
        SourcePolicy.requireOfficialHttps("https://dl.google.com.evil.example/rom.zip");
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsCredentials() {
        SourcePolicy.requireOfficialHttps("https://me:password@dl.google.com/rom.zip");
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsUnreviewedVendor() {
        SourcePolicy.requireOfficialHttps("https://user.vphoneos.com/get_android.php");
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsMultiTenantObjectStorage() {
        SourcePolicy.requireOfficialHttps("https://storage.googleapis.com/arbitrary-bucket/rom.img");
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsCustomPort() {
        SourcePolicy.requireOfficialHttps("https://dl.google.com:8443/rom.zip");
    }
}
