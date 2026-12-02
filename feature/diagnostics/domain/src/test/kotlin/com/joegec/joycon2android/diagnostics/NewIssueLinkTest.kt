package com.joegec.joycon2android.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder

class NewIssueLinkTest {

    private val device = DeviceSummary("3.3.1 (18)", "AYN Thor", "13 (API 33)")

    private fun fields(url: String): Map<String, String> =
        url.substringAfter('?').split('&').associate { pair ->
            val (key, value) = pair.split('=', limit = 2)
            key to URLDecoder.decode(value, "UTF-8")
        }

    @Test
    fun `opens the bug form with the app, device and Android version filled in`() {
        val url = NewIssueLink.bugReport(device, lastCrash = null)

        assertTrue(url.startsWith("https://github.com/JoeGeC/joycon2android/issues/new?"))
        assertEquals(
            mapOf(
                "template" to "bug_report.yml",
                "app-version" to "3.3.1 (18)",
                "device" to "AYN Thor",
                "android-version" to "Android 13 (API 33)",
            ),
            fields(url),
        )
    }

    @Test
    fun `encodes spaces as percent-20, not plus`() {
        val url = NewIssueLink.bugReport(device, lastCrash = null)

        assertTrue(url.contains("device=AYN%20Thor"))
        assertFalse(url.contains('+'))
    }

    @Test
    fun `puts the last crash in the logs field`() {
        val crash = LastCrash(timeMs = 0, thread = "main", stackTrace = "IllegalStateException: boom\n\tat A.b(A.kt:1)\n")

        val logs = fields(NewIssueLink.bugReport(device, crash)).getValue("logs")

        assertEquals("Last crash, on thread main:\nIllegalStateException: boom\n\tat A.b(A.kt:1)", logs)
    }

    @Test
    fun `cuts a long stack trace so the link stays under GitHub's limit`() {
        val crash = LastCrash(timeMs = 0, thread = "main", stackTrace = "\tat Frame.call(Frame.kt:1)\n".repeat(1_000))

        val url = NewIssueLink.bugReport(device, crash)

        assertTrue(url.length < 8_000)
        assertTrue(fields(url).getValue("logs").endsWith("\n…"))
    }
}
