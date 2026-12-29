package com.joegec.joycon2android.gamepad

import android.util.Log
import com.joegec.joycon2android.gamepad.privileged.PrivilegedShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** AYN firmware swaps a new pad for a copy without rumble: docs/virtual-gamepad.md#rumble */
internal class AynPadRepublishing(
    private val scope: CoroutineScope,
    private val resumeDelayMs: Long = RESUME_DELAY_MS,
) {

    private val creating = Mutex()
    private var resume: Job? = null

    suspend fun <T> skipFor(shell: PrivilegedShell, createPad: () -> T): T = creating.withLock {
        resume?.cancel()
        shell.change(from = REPUBLISH, to = SKIP)
        try {
            createPad()
        } finally {
            resume = scope.launch(Dispatchers.IO) { resumeLater(shell) }
        }
    }

    private suspend fun resumeLater(shell: PrivilegedShell) {
        delay(resumeDelayMs)
        creating.withLock {
            try {
                shell.change(from = SKIP, to = REPUBLISH)
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't let the firmware restore the built-in pad", e)
            }
        }
    }

    // The setting is absent on other devices, so it never matches there.
    private fun PrivilegedShell.change(from: Int, to: Int) {
        shell("[ \"$(settings get system $SETTING)\" = $from ] && settings put system $SETTING $to")?.waitFor()
    }

    private companion object {
        const val TAG = "GamepadManager"
        const val SETTING = "no_create_gamepad_button_layout"
        const val REPUBLISH = 0
        const val SKIP = 1

        // The firmware reads the setting up to about 100 ms after a pad appears.
        const val RESUME_DELAY_MS = 1_000L
    }
}
