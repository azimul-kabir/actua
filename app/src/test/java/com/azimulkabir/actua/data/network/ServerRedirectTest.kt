package com.azimulkabir.actua.data.network

import java.net.ProtocolException
import java.net.URL
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Which redirects [UrlConnectionTransport] follows, over real loopback connections. */
class ServerRedirectTest {
    private lateinit var server: MockWebServer
    private lateinit var other: MockWebServer
    private val transport = UrlConnectionTransport()

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
        other = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) = MockResponse().setBody("other")
            }
            start()
        }
    }

    @After fun tearDown() {
        server.shutdown()
        other.shutdown()
    }

    private fun redirect(status: Int, location: String) =
        MockResponse().setResponseCode(status).setHeader("Location", location)

    private fun request(method: String, body: String? = null) = ActualHttpRequest(
        server.url("/start").toUrl(), method,
        mapOf("X-ACTUAL-TOKEN" to "test-token", "X-Custom" to "test-value", "Content-Type" to "application/json"),
        body?.encodeToByteArray(),
    )

    @Test fun aRedirectToAnotherServerIsReturnedInsteadOfFollowed() {
        for (status in listOf(301, 302, 303, 307, 308)) {
            for (method in listOf("GET", "POST")) {
                server.enqueue(redirect(status, other.url("/next").toString()))

                val response = transport.execute(request(method, "{}".takeIf { method == "POST" }))

                assertEquals("$method $status", status, response.status)
            }
        }
        assertEquals(0, other.requestCount)
    }

    @Test fun aLaterRedirectToAnotherServerIsNotFollowedEither() {
        server.enqueue(redirect(302, "/next"))
        server.enqueue(redirect(302, other.url("/next").toString()))

        assertEquals(302, transport.execute(request("GET")).status)
        assertEquals(2, server.requestCount)
        assertEquals(0, other.requestCount)
    }

    @Test fun aGetFollowsRedirectsWithinTheServerAndKeepsItsHeaders() {
        for (status in listOf(301, 302, 303, 307, 308)) {
            server.enqueue(redirect(status, "/next?page=1"))
            server.enqueue(MockResponse().setBody("done"))

            val response = transport.execute(request("GET"))

            assertEquals("done", response.body.decodeToString())
            server.takeRequest()
            val followed = server.takeRequest()
            assertEquals("GET", followed.method)
            assertEquals("/next?page=1", followed.path)
            assertEquals("test-token", followed.getHeader("X-ACTUAL-TOKEN"))
            assertEquals("test-value", followed.getHeader("X-Custom"))
        }
    }

    @Test fun aPostIsRepeatedWithItsBodyOnlyFor307And308() {
        for (status in listOf(307, 308)) {
            server.enqueue(redirect(status, server.url("/next").toString()))
            server.enqueue(MockResponse())
            transport.execute(request("POST", "{}"))
            server.takeRequest()
            val followed = server.takeRequest()
            assertEquals("POST", followed.method)
            assertEquals("{}", followed.body.readUtf8())
        }
        for (status in listOf(301, 302, 303)) {
            server.enqueue(redirect(status, "/next"))
            server.enqueue(MockResponse())
            transport.execute(request("POST", "{}"))
            server.takeRequest()
            val followed = server.takeRequest()
            assertEquals("GET", followed.method)
            assertEquals(0L, followed.bodySize)
            assertNull(followed.getHeader("Content-Type"))
        }
    }

    @Test fun aRedirectLoopStops() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = redirect(302, "/start")
        }
        assertThrows(ProtocolException::class.java) { transport.execute(request("GET")) }
    }

    @Test fun theSameServerMeansTheSameSchemeHostAndPort() {
        val from = ActualHttpRequest(URL("https://budget.example.com/start"), "GET")
        fun follows(location: String?) = sameServerRedirect(from, 302, location) != null

        assertTrue(follows("/next"))
        assertTrue(follows("next"))
        assertTrue(follows("https://BUDGET.example.com:443/next"))
        listOf(
            "http://budget.example.com/next",
            "https://budget.example.com:8443/next",
            "https://example.com/next",
            "https://login.budget.example.com/next",
            "https://budget.example.com.example.org/next",
            "https://budget.example.com@example.org/next",
            "//example.org/next",
            "unknown:next",
            "",
            null,
        ).forEach { assertEquals(it, false, follows(it)) }
        assertNull(sameServerRedirect(from, 200, "/next"))
        assertNotNull(sameServerRedirect(from, 308, "/next"))
    }

    @Test fun theErrorAsksToCheckTheServerAddress() {
        server.enqueue(redirect(302, other.url("/").toString()))

        val error = assertThrows(ActualServerException.Http::class.java) {
            ActualServerClient(transport).loginMethods(server.url("/").toString())
        }

        assertEquals(302, error.status)
        assertTrue(error.message.orEmpty().contains("Check the server address"))
    }
}
