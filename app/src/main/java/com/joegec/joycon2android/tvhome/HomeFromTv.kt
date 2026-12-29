package com.joegec.joycon2android.tvhome

import android.util.Log
import com.joegec.joycon2android.tvpointer.UnfinishedMove
import kotlinx.coroutines.sync.Mutex

/** Android ignores Home while an app on the TV has focus: docs/virtual-gamepad.md#home-from-a-tv */
class HomeFromTv(
    private val apk: String,
    private val tvDisplay: () -> Int?,
    private val unfinished: UnfinishedMove,
    private val runShell: suspend (script: String) -> String?,
) {
    private val working = Mutex()

    suspend fun onHome() {
        val tv = tvDisplay() ?: return
        // Pressed again while still leaving, there's nothing more to do.
        if (!working.tryLock()) return
        try {
            unfinished.setPending(true)
            run(LeaveTvCommand.leave(apk, tv))
        } finally {
            working.unlock()
        }
    }

    suspend fun recover() {
        if (!working.tryLock()) return
        try {
            if (unfinished.isPending()) run(LeaveTvCommand.recover(apk))
        } finally {
            working.unlock()
        }
    }

    private suspend fun run(script: String) {
        val output = runShell(script)?.trim()
        Log.i(TAG, "$output")
        if (output?.endsWith(LeaveTvCommand.FINISHED) == true) unfinished.setPending(false)
    }

    private companion object {
        const val TAG = "HomeFromTv"
    }
}
