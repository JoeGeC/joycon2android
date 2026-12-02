package com.joegec.joycon2android.diagnostics

import android.content.Context
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

internal fun deviceSummary(context: Context): DeviceSummary {
    val appVersion = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        "${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})"
    }.getOrDefault("unknown")
    return DeviceSummary(
        appVersion = appVersion,
        device = "${Build.MANUFACTURER} ${Build.MODEL}",
        android = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    )
}
