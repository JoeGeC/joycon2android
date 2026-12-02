package com.joegec.joycon2android.diagnostics

/** One of Android's records of how the app's process ended. Memory is in kB. */
data class AppExit(
    val timeMs: Long,
    val reason: String,
    val description: String?,
    val importance: String,
    val pssKb: Long,
    val rssKb: Long,
    val trace: String? = null,
)
