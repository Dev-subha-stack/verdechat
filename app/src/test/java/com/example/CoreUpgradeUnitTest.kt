package com.example

import com.example.data.AudioCallFormatters
import com.example.data.NotificationApiClient
import com.example.data.NotifyApiResult
import com.example.data.WorkerHealthStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoreUpgradeUnitTest {

    @Test
    fun `parseHealthResponse recognizes healthy and unconfigured worker JSON`() {
        val healthy = NotificationApiClient.parseHealthResponse(
            code = 200,
            contentType = "application/json; charset=utf-8",
            body = """{"ok":true,"configured":true,"firestoreConfigured":true}""",
        )
        assertTrue(healthy is WorkerHealthStatus.Healthy)

        val unconfigured = NotificationApiClient.parseHealthResponse(
            code = 200,
            contentType = "application/json",
            body = """{"ok":true,"configured":false,"missing":["FCM_PRIVATE_KEY"]}""",
        )
        assertTrue(unconfigured is WorkerHealthStatus.Unconfigured)
    }

    @Test
    fun `parseHealthResponse rejects Hello World plain text and 404 responses`() {
        val plainText = NotificationApiClient.parseHealthResponse(
            code = 200,
            contentType = "text/plain; charset=UTF-8",
            body = "Hello World!",
        )
        assertEquals(WorkerHealthStatus.Misconfigured("non_json_response"), plainText)

        val notFound = NotificationApiClient.parseHealthResponse(
            code = 404,
            contentType = "text/plain",
            body = "error code: 1042",
        )
        assertEquals(WorkerHealthStatus.Misconfigured("http_404"), notFound)
    }

    @Test
    fun `classifyNotifyResponse handles valid JSON, duplicates, retries, and starter pages`() {
        val ok = NotificationApiClient.classifyNotifyResponse(
            code = 200,
            contentType = "application/json",
            body = """{"ok":true,"sent":1}""",
        )
        assertEquals(NotifyApiResult.Success, ok)

        val duplicate = NotificationApiClient.classifyNotifyResponse(
            code = 409,
            contentType = "application/json",
            body = """{"duplicate":true}""",
        )
        assertEquals(NotifyApiResult.Success, duplicate)

        val helloWorld = NotificationApiClient.classifyNotifyResponse(
            code = 200,
            contentType = "text/plain",
            body = "Hello World!",
        )
        assertEquals(
            NotifyApiResult.PermanentError("worker_misconfigured_non_json"),
            helloWorld,
        )

        val authRetry = NotificationApiClient.classifyNotifyResponse(
            code = 401,
            contentType = "application/json",
            body = """{"ok":false,"error":"invalid_token"}""",
        )
        assertEquals(NotifyApiResult.RetryableError("http_401"), authRetry)

        val serverRetry = NotificationApiClient.classifyNotifyResponse(
            code = 503,
            contentType = "application/json",
            body = """{"ok":false}""",
        )
        assertEquals(NotifyApiResult.RetryableError("http_503"), serverRetry)
    }

    @Test
    fun `formatCallTimer handles negative, seconds, minutes, and hours`() {
        assertEquals("00:00", AudioCallFormatters.formatCallTimer(-5L))
        assertEquals("00:09", AudioCallFormatters.formatCallTimer(9L))
        assertEquals("03:45", AudioCallFormatters.formatCallTimer(225L))
        assertEquals("1:02:05", AudioCallFormatters.formatCallTimer(3725L))
    }

    @Test
    fun `formatAudioSeconds and formatPlaybackSpeed match UI labels`() {
        assertEquals("0:00", AudioCallFormatters.formatAudioSeconds(-2L))
        assertEquals("0:07", AudioCallFormatters.formatAudioSeconds(7L))
        assertEquals("2:34", AudioCallFormatters.formatAudioSeconds(154L))

        assertEquals("1x", AudioCallFormatters.formatPlaybackSpeed(1.0f))
        assertEquals("1.5x", AudioCallFormatters.formatPlaybackSpeed(1.5f))
        assertEquals("2x", AudioCallFormatters.formatPlaybackSpeed(2.0f))
    }

    @Test
    fun `resampleWaveformBars returns exact target length and clamps values`() {
        val fromDefault = AudioCallFormatters.resampleWaveformBars(null, targetCount = 28)
        assertEquals(28, fromDefault.size)
        assertTrue(fromDefault.all { it in 14L..100L })

        val clamped = AudioCallFormatters.resampleWaveformBars(listOf(-10L, 50L, 250L), targetCount = 12)
        assertEquals(12, clamped.size)
        assertEquals(14L, clamped.first())
        assertEquals(100L, clamped.last())
    }
}
