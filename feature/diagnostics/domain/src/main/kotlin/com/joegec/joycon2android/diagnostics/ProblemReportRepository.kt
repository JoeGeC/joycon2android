package com.joegec.joycon2android.diagnostics

interface ProblemReportRepository {
    val needsStoragePermission: Boolean

    /** The saved file's name, or null if it couldn't be written. */
    suspend fun saveToDownloads(): String?

    suspend fun newIssueUrl(): String
}
