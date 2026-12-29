package com.joegec.joycon2android.tvhome

interface AndroidTasks {
    fun all(): List<AndroidTask>
    fun setHidden(task: AndroidTask, hidden: Boolean)
    fun moveToDisplay(task: AndroidTask, displayId: Int)
}
