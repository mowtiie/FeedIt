package com.mowtiie.feedit.net;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPOutputStream;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import okhttp3.OkHttpClient;
import okhttp3.tls.HandshakeCertificates;
import okhttp3.tls.HeldCertificate;
import okio.Buffer;

/** FeedFetcher against a local TLS server, so redirects, validators, gzip and cancellation run for real. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class FeedFetcherTest {

    private MockWebServer server;
    private String base;

    @Before
    public void startServer() throws Exception {
        HeldCertificate localhost = new HeldCertificate.Builder()
                .addSubjectAlternativeName("localhost")
                .build();
        HandshakeCertificates serverCerts = new HandshakeCertificates.Builder()
                .heldCertificate(localhost)
                .build();
        HandshakeCertificates clientCerts = new HandshakeCertificates.Builder()
                .addTrustedCertificate(localhost.certificate())
                .build();

        server = new MockWebServer();
        server.useHttps(serverCerts.sslSocketFactory());
        server.start();
        base = "https://localhost:" + server.getPort();

        HttpClients.setFeedClientForTesting(new OkHttpClient.Builder()
                .sslSocketFactory(clientCerts.sslSocketFactory(), clientCerts.trustManager())
                .followRedirects(false)
                .followSslRedirects(false)
                .build());
    }

    @After
    public void stopServer() throws Exception {
        HttpClients.setFeedClientForTesting(null);
        server.close();
    }

    private static MockResponse ok(String body) {
        return new MockResponse.Builder().code(200).body(body).build();
    }

    @Test
    public void success_returnsBodyAndCacheValidators() {
        server.enqueue(new MockResponse.Builder().code(200).body("<rss/>")
                .addHeader("ETag", "\"v1\"")
                .addHeader("Last-Modified", "Wed, 01 Jan 2025 00:00:00 GMT")
                .build());

        FetchResult result = new FeedFetcher().fetch(base + "/feed", null, null);

        assertTrue(result.isSuccess());
        assertArrayEquals("<rss/>".getBytes(StandardCharsets.UTF_8), result.getBody());
        assertEquals("\"v1\"", result.getNewEtag());
        assertEquals("Wed, 01 Jan 2025 00:00:00 GMT", result.getNewLastModified());
    }

    @Test
    public void conditionalRequest_sendsValidatorsAndHandles304() throws Exception {
        server.enqueue(new MockResponse.Builder().code(304).build());

        FetchResult result = new FeedFetcher().fetch(base + "/feed", "\"v1\"", "Wed, 01 Jan 2025 00:00:00 GMT");

        assertTrue(result.isNotModified());
        RecordedRequest request = server.takeRequest();
        assertEquals("\"v1\"", request.getHeaders().get("If-None-Match"));
        assertEquals("Wed, 01 Jan 2025 00:00:00 GMT", request.getHeaders().get("If-Modified-Since"));
    }

    @Test
    public void gzipBodies_areRequestedAndDecodedTransparently() throws Exception {
        ByteArrayOutputStream zipped = new ByteArrayOutputStream();
        try (GZIPOutputStream out = new GZIPOutputStream(zipped)) {
            out.write("<rss>zipped</rss>".getBytes(StandardCharsets.UTF_8));
        }
        server.enqueue(new MockResponse.Builder().code(200)
                .addHeader("Content-Encoding", "gzip")
                .body(new Buffer().write(zipped.toByteArray()))
                .build());

        FetchResult result = new FeedFetcher().fetch(base + "/feed", null, null);

        assertTrue(result.isSuccess());
        assertEquals("<rss>zipped</rss>", new String(result.getBody(), StandardCharsets.UTF_8));
        assertTrue(String.valueOf(server.takeRequest().getHeaders().get("Accept-Encoding")).contains("gzip"));
    }

    @Test
    public void redirectToHttp_isUpgradedToHttpsAndFollowed() throws Exception {
        // Like Blogger sending readers to http://feeds.feedburner.com: the hop must be retried over https.
        server.enqueue(new MockResponse.Builder().code(301)
                .addHeader("Location", "http://localhost:" + server.getPort() + "/moved")
                .build());
        server.enqueue(ok("<rss>moved</rss>"));

        FetchResult result = new FeedFetcher().fetch(base + "/old", null, null);

        assertTrue(result.getErrorMessage(), result.isSuccess());
        assertEquals("<rss>moved</rss>", new String(result.getBody(), StandardCharsets.UTF_8));
        assertEquals("/old", server.takeRequest().getTarget());
        assertEquals("/moved", server.takeRequest().getTarget());
    }

    @Test
    public void relativeRedirect_isResolvedAgainstTheCurrentUrl() throws Exception {
        server.enqueue(new MockResponse.Builder().code(302).addHeader("Location", "../elsewhere/feed.xml").build());
        server.enqueue(ok("<rss/>"));

        FetchResult result = new FeedFetcher().fetch(base + "/a/b/feed", null, null);

        assertTrue(result.isSuccess());
        server.takeRequest();
        assertEquals("/a/elsewhere/feed.xml", server.takeRequest().getTarget());
    }

    @Test
    public void redirectLoops_giveUpWithAClearError() {
        for (int i = 0; i < 8; i++) {
            server.enqueue(new MockResponse.Builder().code(302).addHeader("Location", "/again").build());
        }

        FetchResult result = new FeedFetcher().fetch(base + "/loop", null, null);

        assertTrue(result.isError());
        assertTrue(result.getErrorMessage().contains("Too many redirects"));
    }

    @Test
    public void httpErrors_becomeErrorResultsWithTheStatusInTheMessage() {
        server.enqueue(new MockResponse.Builder().code(404).build());
        server.enqueue(new MockResponse.Builder().code(403).build());

        FetchResult missing = new FeedFetcher().fetch(base + "/missing", null, null);
        FetchResult blocked = new FeedFetcher().fetch(base + "/blocked", null, null);

        assertTrue(missing.getErrorMessage().startsWith("HTTP 404 fetching"));
        assertTrue(blocked.getErrorMessage().contains("blocking automated readers"));
    }

    @Test
    public void bodiesOverTheLimit_areRejected() {
        Buffer huge = new Buffer();
        huge.write(new byte[5 * 1024 * 1024 + 1024]);
        server.enqueue(new MockResponse.Builder().code(200).body(huge).build());

        FetchResult result = new FeedFetcher().fetch(base + "/huge", null, null);

        assertTrue(result.isError());
        assertTrue(result.getErrorMessage().contains("exceeded"));
    }

    @Test
    public void cancelAll_abortsARequestThatIsWaitingOnTheServer() throws Exception {
        server.enqueue(new MockResponse.Builder().code(200).body("<rss/>")
                .headersDelay(30, TimeUnit.SECONDS)
                .build());
        FeedFetcher fetcher = new FeedFetcher(new Object());
        AtomicReference<FetchResult> result = new AtomicReference<>();
        Thread worker = new Thread(() -> result.set(fetcher.fetch(base + "/slow", null, null)));

        long start = System.currentTimeMillis();
        worker.start();
        assertNotNull("the request should reach the server", server.takeRequest(10, TimeUnit.SECONDS));
        fetcher.cancelAll();
        worker.join(10_000);

        assertFalse("fetch() should return once cancelled", worker.isAlive());
        assertTrue(System.currentTimeMillis() - start < 15_000);
        assertNotNull(result.get());
        assertTrue(result.get().isError());
    }

    @Test
    public void cancelAll_leavesOtherFetchersAlone() throws Exception {
        server.enqueue(new MockResponse.Builder().code(200).body("<rss/>")
                .headersDelay(500, TimeUnit.MILLISECONDS)
                .build());
        FeedFetcher keeps = new FeedFetcher(new Object());
        FeedFetcher cancelled = new FeedFetcher(new Object());
        AtomicReference<FetchResult> result = new AtomicReference<>();
        Thread worker = new Thread(() -> result.set(keeps.fetch(base + "/feed", null, null)));

        worker.start();
        assertNotNull(server.takeRequest(10, TimeUnit.SECONDS));
        cancelled.cancelAll();
        worker.join(10_000);

        assertNotNull(result.get());
        assertTrue(result.get().isSuccess());
        assertNull(result.get().getNewEtag());
    }
}
