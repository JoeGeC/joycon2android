package com.joegec.joycon2android.diagnostics

/** [exits] is null below Android 11, [log] when the log couldn't be read. */
data class ProblemReport(
    val generatedAtMs: Long,
    val device: DeviceSummary,
    val lastCrash: LastCrash?,
    val exits: List<AppExit>?,
    val log: List<String>?,
)
