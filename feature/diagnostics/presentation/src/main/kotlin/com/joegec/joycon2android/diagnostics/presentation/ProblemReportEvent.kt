package com.joegec.joycon2android.diagnostics.presentation

sealed interface ProblemReportEvent {
    data class OpenUrl(val url: String) : ProblemReportEvent

    sealed interface Notice : ProblemReportEvent
    data class Saved(val fileName: String) : Notice
    data object SaveFailed : Notice
    data object StorageDenied : Notice
}
