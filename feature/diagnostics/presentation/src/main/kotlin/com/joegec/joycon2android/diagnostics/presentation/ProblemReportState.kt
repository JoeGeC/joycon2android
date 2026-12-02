package com.joegec.joycon2android.diagnostics.presentation

data class ProblemReportState(
    val needsStoragePermission: Boolean = false,
    val busy: Boolean = false,
)
