package com.joegec.joycon2android.diagnostics

import android.content.Context

internal class ProblemReportCollector(
    private val context: Context,
    runShell: suspend (String) -> String?,
) {

    private val crashes = LastCrashStore.of(context)
    private val exits = AppExitReader(context)
    private val deviceState = DeviceStateReader(runShell)
    private val log = AppLogReader()
    private val text = ProblemReportText()

    suspend fun text(): String = text.format(
        ProblemReport(
            generatedAtMs = System.currentTimeMillis(),
            device = deviceSummary(context),
            lastCrash = crashes.read(),
            exits = exits.recent(),
            inputDevices = deviceState.inputDevices(),
            systemSettings = deviceState.systemSettings(),
            log = log.recent(),
        ),
    )
}
