package com.felipeserver.nous_readitlater.data

import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.net.InetAddress
import java.net.Proxy

class HttpHtmlFetcherTest {
    @get:Rule val server = MockWebServer()

    private fun fetcher() = HttpHtmlFetcher(
        OkHttpClient.Builder()
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> =
                    listOf(InetAddress.getByName("127.0.0.1"))
            })
            .proxy(Proxy.NO_PROXY)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .build(),
    )

    @Test fun followsRelativeRedirectAndDoesNotSendOrRetainCredentials() = kotlinx.coroutines.runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(302)
                .addHeader("Location", "/final")
                .addHeader("Set-Cookie", "session=secret; Path=/"),
        )
        server.enqueue(
            MockResponse().addHeader("Content-Type", "text/html; charset=UTF-8")
                .setBody("<html><body><article>Public article</article></body></html>"),
        )

        val result = fetcher().fetch(server.url("/start").toString())
        assertEquals(server.url("/final").toString(), result.finalUrl)
        assertTrue(result.html.contains("Public article"))

        val first = server.takeRequest()
        val second = server.takeRequest()
        for (request in listOf(first, second)) {
            assertNull(request.getHeader("Authorization"))
            assertNull(request.getHeader("Cookie"))
            assertNull(request.getHeader("Referer"))
            assertEquals("Folio/1.0 (Android)", request.getHeader("User-Agent"))
        }
    }

    @Test fun followsAtMostFiveRedirects() = kotlinx.coroutines.runBlocking {
        repeat(5) { index ->
            server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", "/r${index + 1}"))
        }
        server.enqueue(MockResponse().addHeader("Content-Type", "text/html").setBody("<article>done</article>"))

        val result = fetcher().fetch(server.url("/r0").toString())
        assertTrue(result.html.contains("done"))
        assertEquals(6, server.requestCount)
    }

    @Test fun rejectsSixthRedirectAndUnsupportedOrCredentialedTargets() = kotlinx.coroutines.runBlocking {
        repeat(6) { index ->
            server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", "/loop${index + 1}"))
        }
        assertTrue(runCatching { fetcher().fetch(server.url("/loop0").toString()) }.exceptionOrNull() is IllegalStateException)
        assertEquals(6, server.requestCount)

        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", "file:///etc/passwd"))
        assertTrue(runCatching { fetcher().fetch(server.url("/scheme").toString()) }.exceptionOrNull() is IllegalArgumentException)

        server.enqueue(
            MockResponse().setResponseCode(302)
                .addHeader("Location", "http://user:secret@localhost:${server.port}/private"),
        )
        assertTrue(runCatching { fetcher().fetch(server.url("/credentials").toString()) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun rejectsPartialResponsesAndNonHtmlBodies() = kotlinx.coroutines.runBlocking {
        server.enqueue(MockResponse().setResponseCode(206).addHeader("Content-Range", "bytes 0-9/20").setBody("partial"))
        assertTrue(runCatching { fetcher().fetch(server.url("/partial").toString()) }.exceptionOrNull() is CaptureHttpException)

        server.enqueue(MockResponse().addHeader("Content-Type", "text/plain").setBody("not html"))
        assertTrue(runCatching { fetcher().fetch(server.url("/text").toString()) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun productionFetcherRejectsLoopbackBeforeOpeningConnection() = kotlinx.coroutines.runBlocking {
        server.enqueue(MockResponse().setBody("<article>must not be fetched</article>"))
        val failure = runCatching { HttpHtmlFetcher().fetch(server.url("/private").toString()) }.exceptionOrNull()
        assertTrue(failure is java.net.UnknownHostException)
        assertEquals(0, server.requestCount)
    }


    @Test fun doesNotRetryOrBypassAuthenticationAndPaywallResponses() = kotlinx.coroutines.runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("authentication required"))
        val authentication = runCatching { fetcher().fetch(server.url("/auth").toString()) }.exceptionOrNull()
        assertTrue(authentication is CaptureHttpException)
        assertEquals(401, (authentication as CaptureHttpException).status)
        assertNull(server.takeRequest().getHeader("Authorization"))

        server.enqueue(MockResponse().setResponseCode(403).setBody("payment required"))
        val paywall = runCatching { fetcher().fetch(server.url("/paywall").toString()) }.exceptionOrNull()
        assertTrue(paywall is CaptureHttpException)
        assertEquals(403, (paywall as CaptureHttpException).status)
        assertNull(server.takeRequest().getHeader("Cookie"))
    }

}
