package com.mowtiie.feedit.net;

import androidx.annotation.VisibleForTesting;

import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.OkHttpClient;

/**
 * The app's HTTP clients. They share one connection pool, so feeds from the same host reuse a
 * connection, and OkHttp's fast fallback (on by default) races IPv4 against IPv6 instead of
 * trying each address in turn. On a network where IPv6 is advertised but broken, the old
 * {@code HttpURLConnection} spent 15 seconds on every unreachable IPv6 address before it
 * tried IPv4, which made a cold sync take about two minutes.
 */
public final class HttpClients {

    private static final int CONNECT_TIMEOUT_SECONDS = 15;
    private static final int READ_TIMEOUT_SECONDS = 15;
    /** Upper bound for one request, so a server that trickles bytes can't hold a sync forever. */
    private static final int CALL_TIMEOUT_SECONDS = 60;

    private static volatile OkHttpClient feeds;

    private HttpClients() {
    }

    /**
     * For feed and web-page requests. It does not follow redirects: {@link SafeHttp} does, so it
     * can upgrade an {@code http://} hop to {@code https://}.
     */
    public static OkHttpClient feeds() {
        OkHttpClient client = feeds;
        if (client == null) {
            synchronized (HttpClients.class) {
                client = feeds;
                if (client == null) {
                    client = new OkHttpClient.Builder()
                            .followRedirects(false)
                            .followSslRedirects(false)
                            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .build();
                    feeds = client;
                }
            }
        }
        return client;
    }

    /** For images: the same pool and settings, but with the redirects a CDN usually sends. */
    public static OkHttpClient images() {
        return feeds().newBuilder()
                .followRedirects(true)
                .followSslRedirects(true)
                .build();
    }

    /** Cancels every in-flight request that was started with {@code tag}. Other requests are untouched. */
    public static void cancelTagged(Object tag) {
        if (tag == null) {
            return;
        }
        OkHttpClient client = feeds;
        if (client == null) {
            return;
        }
        for (Call call : client.dispatcher().runningCalls()) {
            if (tag.equals(call.request().tag())) {
                call.cancel();
            }
        }
    }

    @VisibleForTesting
    static void setFeedClientForTesting(OkHttpClient client) {
        synchronized (HttpClients.class) {
            feeds = client;
        }
    }
}
