package com.joegec.joycon2android.diagnostics

import java.net.URLEncoder

/** Fills the bug form's fields by id: .github/ISSUE_TEMPLATE/bug_report.yml */
object NewIssueLink {

    private const val BUG_FORM = "https://github.com/JoeGeC/joycon2android/issues/new?template=bug_report.yml"

    // GitHub refuses a URL past ~8 KB, and encoding a stack trace roughly doubles it.
    private const val MAX_CRASH_CHARS = 2_000

    fun bugReport(device: DeviceSummary, lastCrash: LastCrash?): String = buildString {
        append(BUG_FORM)
        field("app-version", device.appVersion)
        field("device", device.device)
        field("android-version", "Android ${device.android}")
        lastCrash?.let { field("logs", crashExcerpt(it)) }
    }

    private fun crashExcerpt(crash: LastCrash): String {
        val trace = crash.stackTrace.trimEnd()
        val excerpt = if (trace.length <= MAX_CRASH_CHARS) trace else trace.take(MAX_CRASH_CHARS) + "\n…"
        return "Last crash, on thread ${crash.thread}:\n$excerpt"
    }

    private fun StringBuilder.field(id: String, value: String) {
        append('&').append(id).append('=').append(encode(value))
    }

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
