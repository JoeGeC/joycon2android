package com.joegec.joycon2android.diagnostics

import android.content.Context

internal class ProblemReportCollector(private val context: Context) {

    private val crashes = LastCrashStore.of(context)
    private val exits = AppExitReader(context)
    private val log = AppLogReader()
    private val text = ProblemReportText()

    fun text(): String = text.format(
        ProblemReport(
            generatedAtMs = System.currentTimeMillis(),
            device = deviceSummary(context),
            lastCrash = crashes.read(),
            exits = exits.recent(),
            log = log.recent(),
        ),
    )
}
