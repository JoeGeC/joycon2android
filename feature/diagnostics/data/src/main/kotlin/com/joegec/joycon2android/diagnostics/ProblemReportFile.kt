package com.joegec.joycon2android.diagnostics

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object ProblemReportFile {
    const val MIME_TYPE = "text/plain"

    // Timestamped, so a second save sits beside the first rather than replacing it.
    fun name(nowMs: Long): String =
        "joycon2android-report-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))}.txt"
}
