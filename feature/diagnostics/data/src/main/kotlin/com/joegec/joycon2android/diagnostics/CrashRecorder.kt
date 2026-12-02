package com.joegec.joycon2android.diagnostics

import android.content.Context
import kotlin.system.exitProcess

class CrashRecorder internal constructor(
    private val store: LastCrashStore,
    private val clock: () -> Long,
    private val next: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, error: Throwable) {
        runCatching { store.write(LastCrash(clock(), thread.name, error.stackTraceToString())) }
        next?.uncaughtException(thread, error) ?: exitProcess(CRASH_EXIT_STATUS)
    }

    companion object {
        private const val CRASH_EXIT_STATUS = 10

        /** Hands on to Android's own handler, so the crash still kills the process and reaches logcat. */
        fun install(context: Context) {
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler(
                CrashRecorder(LastCrashStore.of(context), System::currentTimeMillis, previous),
            )
        }
    }
}
