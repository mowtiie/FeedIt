package com.mowtiie.feedit.net;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Opens HTTP requests the way a reader needs: redirects are followed manually so that
 * a hop to {@code http://} is upgraded to {@code https://}. Android blocks cleartext traffic
 * and an https-to-http redirect would otherwise fail, which breaks feeds such as Blogger
 * (redirects to http://feeds.feedburner.com).
 */
public final class SafeHttp {

    private static final int MAX_REDIRECTS = 5;

    private SafeHttp() {
    }

    /** Upgrades an {@code http://} URL to {@code https://}; other URLs are returned unchanged. */
    public static String upgradeToHttps(String url) {
        if (url != null && url.regionMatches(true, 0, "http://", 0, 7)) {
            return "https://" + url.substring(7);
        }
        return url;
    }

    /** Resolves a {@code Location} header (possibly relative) against the current URL, upgrading http to https. */
    public static String resolveRedirect(String currentUrl, String location) throws MalformedURLException {
        return upgradeToHttps(new URL(new URL(currentUrl), location).toString());
    }

    static boolean isRedirect(int status) {
        return status == HttpURLConnection.HTTP_MOVED_PERM
                || status == HttpURLConnection.HTTP_MOVED_TEMP
                || status == HttpURLConnection.HTTP_SEE_OTHER
                || status == 307
                || status == 308;
    }

    /**
     * Requests the URL, follows up to five redirects and returns the final response. The caller must
     * close it. {@code tag}, if given, marks every request so {@link HttpClients#cancelTagged} can
     * cancel them while they are in flight.
     */
    public static Response open(String url, int connectTimeoutMs, int readTimeoutMs,
                                Map<String, String> headers, @Nullable Object tag) throws IOException {
        OkHttpClient client = HttpClients.feeds().newBuilder()
                .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
                .build();

        String current = upgradeToHttps(url);
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            Request.Builder request = new Request.Builder();
            try {
                request.url(current);
            } catch (IllegalArgumentException e) {
                throw new MalformedURLException("Not a valid URL: " + current);
            }
            for (Map.Entry<String, String> header : headers.entrySet()) {
                request.header(header.getKey(), header.getValue());
            }
            if (tag != null) {
                request.tag(tag);
            }

            Response response = client.newCall(request.build()).execute();
            String location = response.header("Location");
            if (!isRedirect(response.code()) || location == null) {
                return response;
            }
            response.close();
            current = resolveRedirect(current, location);
        }
        throw new IOException("Too many redirects");
    }
}
