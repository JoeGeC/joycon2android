package com.joegec.joycon2android.tvpointer

import android.util.Log
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Puts the pointer on a TV that shows an app of its own: docs/virtual-gamepad.md#pointer-on-tv */
class TvPointer(
    private val mouseName: String,
    private val screensWithTv: () -> TvScreens?,
    private val secondScreen: () -> Int?,
    private val unfinishedMove: UnfinishedMove,
    private val runShell: suspend (script: String) -> String?,
) {
    private val working = Mutex()
    private var gaveUpOn: Int? = null

    suspend fun moveToTv() = working.withLock {
        val screens = screensWithTv() ?: return@withLock
        if (!restoreUnfinished()) return@withLock
        val pointer = readPointer() ?: return@withLock
        when {
            screens.tv !in pointer.withContent -> gaveUpOn = null
            pointer.on == null || pointer.on == screens.tv || gaveUpOn == screens.tv -> Unit
            else -> move(screens)
        }
    }

    /** Puts back what an interrupted move left changed. */
    suspend fun recover() {
        working.withLock { restoreUnfinished() }
    }

    private suspend fun move(screens: TvScreens) {
        unfinishedMove.setPending(true)
        if (!finishes(PointerMoveScript.move(screens.second))) return
        unfinishedMove.setPending(false)
        val on = readPointer()?.on
        Log.i(TAG, "Moved the pointer: on display $on, TV is ${screens.tv}")
        // Each try may flicker the second screen, so one that failed waits for the TV to change.
        gaveUpOn = screens.tv.takeIf { on != it }
    }

    private suspend fun restoreUnfinished(): Boolean {
        if (!unfinishedMove.isPending()) return true
        val second = secondScreen() ?: return false
        return finishes(PointerMoveScript.restore(second)).also { if (it) unfinishedMove.setPending(false) }
    }

    private suspend fun finishes(script: String): Boolean =
        runShell(script)?.trim()?.endsWith(PointerMoveScript.FINISHED) == true

    private suspend fun readPointer(): PointerScreens? =
        runShell(PointerScreens.DUMP)?.let { PointerScreens.parse(it, mouseName) }

    private companion object {
        const val TAG = "TvPointer"
    }
}
