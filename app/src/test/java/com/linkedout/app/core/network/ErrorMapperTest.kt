package com.linkedout.app.core.network

import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.common.ChallengeKind
import com.linkedout.app.core.common.ErrorPresentation
import com.linkedout.app.core.common.present
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * ErrorMapper.fromStatus and fromThrowable, then what present() shows: the profile when the call named one, the page
 * alone when it did not, never the host, the status code, a number of seconds, a selector set or an exception's text.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/core/network/ErrorMapperTest.kt#ErrorMapperTest
 * not ported: Frontr's body cases (a 400 naming "not found", "takedown", "private", "banned"): LinkedIn answers none.
 */
class ErrorMapperTest {

    private val host = "www.linkedin.com"
    private val url = "https://www.linkedin.com/in/someone"

    private fun assertNothingTechnical(shown: ErrorPresentation, code: Int) {
        val words = shown.headline + " " + shown.explanation
        assertFalse(words, "linkedin.com" in words)
        assertFalse(words, code.toString() in words)
        assertFalse(words, "second" in words.lowercase())
        assertFalse(words, "selector" in words.lowercase())
        assertFalse(words, "Exception" in words)
        assertFalse(words, words.trimEnd().endsWith("."))
    }

    @Test
    fun `a usable answer is no error`() {
        assertNull(ErrorMapper.fromStatus(host, url, 200, null))
        assertNull(ErrorMapper.fromStatus(host, url, 204, null, handle = "someone"))
    }

    @Test
    fun `a page gone with a handle names the profile`() {
        listOf(404, 410).forEach { code ->
            val error = ErrorMapper.fromStatus(host, url, code, null, handle = "someone")
            assertEquals(AppError.AccountNotFound("someone"), error)
            val shown = error!!.present()
            assertEquals("This profile is not there", shown.headline)
            assertNothingTechnical(shown, code)
        }
    }

    @Test
    fun `a page gone without a handle names the page, never the host`() {
        listOf(404, 410).forEach { code ->
            val error = ErrorMapper.fromStatus(host, url, code, null)
            assertEquals(AppError.AccountNotFound(host), error)
            val shown = error!!.present()
            assertEquals("This page is not there", shown.headline)
            assertEquals("", shown.explanation)
            assertNothingTechnical(shown, code)
        }
    }

    @Test
    fun `other refusals stay the service's, with nothing technical shown`() {
        val rate = ErrorMapper.fromStatus(host, url, 429, 30, handle = "someone")
        assertEquals(AppError.RateLimited(host, 30), rate)
        assertNothingTechnical(rate!!.present(), 30)
        val server = ErrorMapper.fromStatus(host, url, 503, null)
        assertEquals(AppError.ServerError(host, 503), server)
        assertNothingTechnical(server!!.present(), 503)
        val refused = ErrorMapper.fromStatus(host, url, 403, null)
        assertEquals(AppError.ClientRefused(host, 403), refused)
        assertNothingTechnical(refused!!.present(), 403)
        val denied = ErrorMapper.fromStatus(host, url, ErrorMapper.LINKEDIN_DENIED, null)
        assertEquals(AppError.ClientRefused(host, 999), denied)
        assertEquals("LinkedIn is blocking guests", denied!!.present().headline)
        assertNothingTechnical(denied.present(), 999)
    }

    @Test
    fun `an exception's text never reaches the reader`() {
        listOf(
            java.net.UnknownHostException("www.linkedin.com: no address"),
            javax.net.ssl.SSLException("www.linkedin.com certificate expired"),
            java.net.SocketTimeoutException("timeout after 20 seconds"),
            java.net.ConnectException("www.linkedin.com refused"),
            IllegalStateException("Exception at selector 7")
        ).forEach { thrown ->
            val shown = ErrorMapper.fromThrowable(host, thrown).present()
            assertNothingTechnical(shown, 7)
            assertFalse(shown.headline, thrown.message!! in shown.headline + shown.explanation)
        }
    }

    @Test
    fun `every case is a title and at most one short line`() {
        listOf(
            AppError.Offline,
            AppError.DnsFailure(host),
            AppError.TlsFailure(host, "handshake failed"),
            AppError.Timeout(host, 20_000),
            AppError.ClientRefused(host, 200),
            AppError.ChallengeRequired(host, url, ChallengeKind.WAF_BLOCK, 403),
            AppError.ChallengeRequired(host, url, ChallengeKind.JS_INTERSTITIAL, 200),
            AppError.RateLimited(host, null),
            AppError.AccountUnavailable("someone", "LinkedIn asked for a sign in from Google"),
            AppError.AccountUnavailable("", "LinkedIn asked for a sign in"),
            AppError.PostUnavailable(host, "The page came back almost empty"),
            AppError.ParseFailure(host, 3, "<html>"),
            AppError.StorageFailure("ENOSPC"),
            AppError.Unknown("NullPointerException: x")
        ).forEach { error ->
            val shown = error.present()
            assertNothingTechnical(shown, 20)
            assertFalse(shown.explanation, ". " in shown.headline + shown.explanation)
            assertFalse(shown.explanation, "Google" in shown.explanation || "empty" in shown.explanation)
        }
    }
}
