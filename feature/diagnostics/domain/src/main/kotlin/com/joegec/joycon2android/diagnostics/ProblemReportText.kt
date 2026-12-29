package com.joegec.joycon2android.diagnostics

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ProblemReportText(timeZone: TimeZone = TimeZone.getDefault()) {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).apply { this.timeZone = timeZone }

    fun format(report: ProblemReport): String = buildString {
        appendLine("Joycon2Android problem report")
        appendLine("Generated: ${time(report.generatedAtMs)}")
        appendLine("App: ${report.device.appVersion}")
        appendLine("Device: ${report.device.device}")
        appendLine("Android: ${report.device.android}")
        section("Last crash") { lastCrash(report.lastCrash) }
        section("Recent exits, newest first") { exits(report.exits) }
        section("Input devices") { shellLines(report.inputDevices) }
        section("System settings") { shellLines(report.systemSettings) }
        section("Recent log") { appendLine(report.log?.joinToString("\n") ?: "Couldn't read the log") }
    }

    private fun StringBuilder.lastCrash(crash: LastCrash?) {
        if (crash == null) {
            appendLine(NONE)
            return
        }
        appendLine("${time(crash.timeMs)} on thread ${crash.thread}")
        appendLine(crash.stackTrace.trimEnd())
    }

    private fun StringBuilder.exits(exits: List<AppExit>?) {
        when {
            exits == null -> appendLine("Only recorded on Android 11 or later")
            exits.isEmpty() -> appendLine(NONE)
            else -> exits.forEach { exit(it) }
        }
    }

    private fun StringBuilder.exit(exit: AppExit) {
        appendLine(
            "${time(exit.timeMs)}  ${exit.reason}  importance ${exit.importance}  " +
                "pss ${exit.pssKb / KB_PER_MB} MB  rss ${exit.rssKb / KB_PER_MB} MB",
        )
        exit.description?.takeIf { it.isNotBlank() }?.let { appendLine("  $it") }
        exit.trace?.let { appendLine(it.trimEnd().prependIndent("  ")) }
    }

    private fun StringBuilder.shellLines(lines: List<String>?) {
        appendLine(lines?.joinToString("\n") ?: "Couldn't read them. Is Shizuku running?")
    }

    private inline fun StringBuilder.section(title: String, body: StringBuilder.() -> Unit) {
        appendLine()
        appendLine("== $title ==")
        body()
    }

    private fun time(ms: Long): String = dateFormat.format(Date(ms))

    private companion object {
        const val NONE = "None recorded"
        const val KB_PER_MB = 1024
    }
}
