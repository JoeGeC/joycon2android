package com.joegec.joycon2android.androidkeys

import android.util.Log
import com.joegec.joycon2android.gamepad.privileged.PrivilegedShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Runs a script as the shell user and returns what it printed, or null without a shell. */
class ShellOutput(private val readyShell: () -> PrivilegedShell?) {

    suspend operator fun invoke(script: String): String? = withContext(Dispatchers.IO) {
        val proc = readyShell()?.shell(script) ?: return@withContext null
        try {
            proc.inputStream.bufferedReader().readText().also { proc.waitFor() }
        } catch (e: Exception) {
            Log.w(TAG, "Shell script failed", e)
            null
        } finally {
            proc.destroy()
        }
    }

    private companion object {
        const val TAG = "ShellOutput"
    }
}
