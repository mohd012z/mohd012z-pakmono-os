package com.pakmono.os.core;
import java.net.URI;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Secure official-source allowlist. No private vendor or redirect endpoints. */
public final class SourcePolicy {
    private static final Set<String> ALLOWED = new HashSet<>(
        Arrays.asList("dl.google.com","storage.googleapis.com","download.lineageos.org"));
    private SourcePolicy() {}
    public static URI requireOfficialHttps(String candidate) {
        try {
            URI u = new URI(candidate);
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getUserInfo()!=null
                || u.getRawFragment()!=null || u.getHost()==null || u.getPort()!=-1)
                throw new IllegalArgumentException("Source must use HTTPS without credentials, fragments or custom ports");
            String host=u.getHost().toLowerCase(Locale.ROOT);
            if (!ALLOWED.contains(host))
                throw new IllegalArgumentException("Source host is not on the official-source allowlist");
            return u;
        } catch (java.net.URISyntaxException invalid) {
            throw new IllegalArgumentException("Invalid source URL",invalid);
        }
    }
}
