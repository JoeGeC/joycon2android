package com.joegec.joycon2android.diagnostics

import android.content.Context
import java.io.File

/** One crash, overwritten by the next. File: the time in ms, the thread, then the stack trace. */
internal class LastCrashStore(private val file: File) {

    fun write(crash: LastCrash) {
        file.parentFile?.mkdirs()
        file.writeText("${crash.timeMs}\n${crash.thread}\n${crash.stackTrace}")
    }

    fun read(): LastCrash? {
        if (!file.exists()) return null
        val parts = file.readText().split('\n', limit = 3)
        val timeMs = parts.firstOrNull()?.toLongOrNull() ?: return null
        if (parts.size < 3) return null
        return LastCrash(timeMs, parts[1], parts[2])
    }

    companion object {
        fun of(context: Context) = LastCrashStore(File(context.filesDir, "diagnostics/last-crash.txt"))
    }
}
