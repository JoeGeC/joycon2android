package com.joegec.joycon2android.tvhome

data class AndroidTask(
    val id: Int,
    val displayId: Int,
    val visible: Boolean,
    val home: Boolean,
    val fullscreen: Boolean,
    val packageName: String?,
    /** Android's own handle on the task. */
    val token: Any,
)
