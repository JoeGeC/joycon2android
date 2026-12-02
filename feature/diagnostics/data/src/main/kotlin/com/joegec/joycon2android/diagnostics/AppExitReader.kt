package com.joegec.joycon2android.diagnostics

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi

internal class AppExitReader(private val context: Context) {

    fun recent(): List<AppExit>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val activityManager = context.getSystemService(ActivityManager::class.java) ?: return null
        return runCatching {
            activityManager.getHistoricalProcessExitReasons(context.packageName, 0, MAX_EXITS).map(::appExit)
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun appExit(info: ApplicationExitInfo) = AppExit(
        timeMs = info.timestamp,
        reason = ExitNames.reason(info.reason),
        description = info.description,
        importance = ExitNames.importance(info.importance),
        pssKb = info.pss,
        rssKb = info.rss,
        trace = if (info.reason == ApplicationExitInfo.REASON_ANR) anrTrace(info) else null,
    )

    // A native crash's trace is a binary tombstone, so only an ANR's is kept.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun anrTrace(info: ApplicationExitInfo): String? = runCatching {
        info.traceInputStream?.bufferedReader()?.use { reader ->
            reader.lineSequence().take(MAX_TRACE_LINES).joinToString("\n")
        }
    }.getOrNull()

    private companion object {
        const val MAX_EXITS = 10
        const val MAX_TRACE_LINES = 300
    }
}
