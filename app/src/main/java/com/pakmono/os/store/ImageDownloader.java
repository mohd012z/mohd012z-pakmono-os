package com.pakmono.os.store;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Network;
import com.pakmono.os.core.SourcePolicy;
import java.net.HttpURLConnection;
import java.net.URI;
import javax.net.ssl.HttpsURLConnection;

/** Explicit Wi-Fi-only verified transfer from a small set of official sources. */
public final class ImageDownloader {
    private ImageDownloader() {}
    public static ImageStore.Imported downloadVerified(Context context, String directUrl, String expectedSha256)
            throws Exception {
        URI uri = SourcePolicy.requireOfficialHttps(directUrl);
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network active = cm == null ? null : cm.getActiveNetwork();
        NetworkCapabilities caps = cm == null || active == null ? null : cm.getNetworkCapabilities(active);
        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            throw new SecurityException("Wi-Fi is required; mobile-data downloads are blocked");
        HttpsURLConnection connection = (HttpsURLConnection) active.openConnection(uri.toURL());
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept-Encoding","identity");
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK)
                throw new java.io.IOException("Download declined (HTTP "+status+"); redirects are not followed");
            long declaredLength = connection.getContentLengthLong();
            if (declaredLength > ImageStore.MAX_IMAGE_BYTES)
                throw new IllegalStateException("Download exceeds 6 GiB limit");
            return ImageStore.storeVerified(context,connection.getInputStream(),expectedSha256);
        } finally {
            connection.disconnect();
        }
    }
}
