package com.joegec.joycon2android.diagnostics

import android.app.ActivityManager.RunningAppProcessInfo
import android.app.ApplicationExitInfo

internal object ExitNames {

    fun reason(reason: Int): String = REASONS[reason] ?: "REASON_$reason"

    fun importance(importance: Int): String = IMPORTANCES[importance] ?: importance.toString()

    private val REASONS = mapOf(
        ApplicationExitInfo.REASON_UNKNOWN to "UNKNOWN",
        ApplicationExitInfo.REASON_EXIT_SELF to "EXIT_SELF",
        ApplicationExitInfo.REASON_SIGNALED to "SIGNALED",
        ApplicationExitInfo.REASON_LOW_MEMORY to "LOW_MEMORY",
        ApplicationExitInfo.REASON_CRASH to "CRASH",
        ApplicationExitInfo.REASON_CRASH_NATIVE to "CRASH_NATIVE",
        ApplicationExitInfo.REASON_ANR to "ANR",
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE to "INITIALIZATION_FAILURE",
        ApplicationExitInfo.REASON_PERMISSION_CHANGE to "PERMISSION_CHANGE",
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE to "EXCESSIVE_RESOURCE_USAGE",
        ApplicationExitInfo.REASON_USER_REQUESTED to "USER_REQUESTED",
        ApplicationExitInfo.REASON_USER_STOPPED to "USER_STOPPED",
        ApplicationExitInfo.REASON_DEPENDENCY_DIED to "DEPENDENCY_DIED",
        ApplicationExitInfo.REASON_OTHER to "OTHER",
        ApplicationExitInfo.REASON_FREEZER to "FREEZER",
        ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE to "PACKAGE_STATE_CHANGE",
        ApplicationExitInfo.REASON_PACKAGE_UPDATED to "PACKAGE_UPDATED",
    )

    private val IMPORTANCES = mapOf(
        RunningAppProcessInfo.IMPORTANCE_FOREGROUND to "FOREGROUND",
        RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE to "FOREGROUND_SERVICE",
        RunningAppProcessInfo.IMPORTANCE_VISIBLE to "VISIBLE",
        RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE to "PERCEPTIBLE",
        RunningAppProcessInfo.IMPORTANCE_SERVICE to "SERVICE",
        RunningAppProcessInfo.IMPORTANCE_CANT_SAVE_STATE to "CANT_SAVE_STATE",
        RunningAppProcessInfo.IMPORTANCE_CACHED to "CACHED",
        RunningAppProcessInfo.IMPORTANCE_GONE to "GONE",
    )
}
