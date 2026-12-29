package com.joegec.joycon2android.diagnostics

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProblemReports(
    private val context: Context,
    runShell: suspend (String) -> String?,
) : ProblemReportRepository {

    private val collector = ProblemReportCollector(context, runShell)
    private val downloads = DownloadsWriter(context)
    private val crashes = LastCrashStore.of(context)

    override val needsStoragePermission: Boolean get() = downloads.needsStoragePermission

    override suspend fun saveToDownloads(): String? = withContext(Dispatchers.IO) {
        val name = ProblemReportFile.name(System.currentTimeMillis())
        name.takeIf { downloads.write(it, ProblemReportFile.MIME_TYPE, collector.text()) }
    }

    override suspend fun newIssueUrl(): String = withContext(Dispatchers.IO) {
        NewIssueLink.bugReport(deviceSummary(context), crashes.read())
    }
}
