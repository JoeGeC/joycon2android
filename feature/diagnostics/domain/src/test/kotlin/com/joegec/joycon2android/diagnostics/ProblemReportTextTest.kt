package com.joegec.joycon2android.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ProblemReportTextTest {

    private val text = ProblemReportText(TimeZone.getTimeZone("UTC"))
    private val device = DeviceSummary("3.3.1 (18)", "AYN Thor", "13 (API 33)")

    private fun report(
        lastCrash: LastCrash? = null,
        exits: List<AppExit>? = emptyList(),
        inputDevices: List<String>? = emptyList(),
        systemSettings: List<String>? = emptyList(),
        log: List<String>? = emptyList(),
    ) = ProblemReport(generatedAtMs = 0, device, lastCrash, exits, inputDevices, systemSettings, log)

    @Test
    fun `heads the report with the app, device and Android version`() {
        val lines = text.format(report()).lines()

        assertEquals(
            listOf(
                "Joycon2Android problem report",
                "Generated: 1970-01-01 00:00:00 +0000",
                "App: 3.3.1 (18)",
                "Device: AYN Thor",
                "Android: 13 (API 33)",
            ),
            lines.take(5),
        )
    }

    @Test
    fun `gives the last crash's time, thread and stack trace`() {
        val crash = LastCrash(timeMs = 60_000, thread = "main", stackTrace = "IllegalStateException: boom\n\tat Foo.bar(Foo.kt:1)\n")

        val report = text.format(report(lastCrash = crash))

        assertTrue(report.contains("== Last crash ==\n1970-01-01 00:01:00 +0000 on thread main\nIllegalStateException: boom\n\tat Foo.bar(Foo.kt:1)\n"))
    }

    @Test
    fun `lists each exit with its reason, memory and indented trace`() {
        val exit = AppExit(
            timeMs = 0,
            reason = "ANR",
            description = "Input dispatching timed out",
            importance = "FOREGROUND_SERVICE",
            pssKb = 204_800,
            rssKb = 307_200,
            trace = "\"main\" prio=5\n  at Foo",
        )

        val report = text.format(report(exits = listOf(exit)))

        assertTrue(
            report.contains(
                "1970-01-01 00:00:00 +0000  ANR  importance FOREGROUND_SERVICE  pss 200 MB  rss 300 MB\n" +
                    "  Input dispatching timed out\n" +
                    "  \"main\" prio=5\n" +
                    "    at Foo\n",
            ),
        )
    }

    @Test
    fun `lists the input devices and system settings`() {
        val report = text.format(report(inputDevices = listOf("  Devices:", "    1: Pad"), systemSettings = listOf("font_scale=1.0")))

        assertTrue(report.contains("== Input devices ==\n  Devices:\n    1: Pad\n"))
        assertTrue(report.contains("== System settings ==\nfont_scale=1.0\n"))
    }

    @Test
    fun `says when nothing was recorded or could be read`() {
        val report = text.format(report(exits = null, inputDevices = null, systemSettings = null, log = null))

        assertTrue(report.contains("== Last crash ==\nNone recorded\n"))
        assertTrue(report.contains("== Recent exits, newest first ==\nOnly recorded on Android 11 or later\n"))
        assertTrue(report.contains("== Input devices ==\nCouldn't read them. Is Shizuku running?\n"))
        assertTrue(report.contains("== System settings ==\nCouldn't read them. Is Shizuku running?\n"))
        assertTrue(report.contains("== Recent log ==\nCouldn't read the log\n"))
    }
}
