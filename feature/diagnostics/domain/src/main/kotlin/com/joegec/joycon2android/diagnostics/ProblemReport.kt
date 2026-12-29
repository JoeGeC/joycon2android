package com.joegec.joycon2android.diagnostics

/** [exits] is null below Android 11, the other lists when they couldn't be read. */
data class ProblemReport(
    val generatedAtMs: Long,
    val device: DeviceSummary,
    val lastCrash: LastCrash?,
    val exits: List<AppExit>?,
    val inputDevices: List<String>?,
    val systemSettings: List<String>?,
    val log: List<String>?,
)
