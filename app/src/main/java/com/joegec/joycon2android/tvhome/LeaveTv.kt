package com.joegec.joycon2android.tvhome

/** Puts the TV's app to sleep behind the launcher, so the TV mirrors again: docs/virtual-gamepad.md#home-from-a-tv */
class LeaveTv(
    private val tasks: AndroidTasks,
    private val pressHomeOnTopScreen: () -> Unit,
    private val pause: (ms: Long) -> Unit,
) {

    /** Returns the packages it took off the TV. */
    fun leave(tv: Int): List<String?> {
        val running = tasks.all()
        val launchers = running.filter { it.home }.map { it.packageName }
        val onTv = running.filter { it.displayId == tv && it.visible && it.fullscreen && it.packageName !in launchers }
        if (onTv.isNotEmpty()) sleepBehindLauncher(onTv)
        return onTv.map { it.packageName }
    }

    /** Shows whatever an interrupted [leave] left hidden. */
    fun recover() = tasks.all().filter { it.fullscreen && !it.visible && !it.home }.forEach { tasks.setHidden(it, false) }

    private fun sleepBehindLauncher(onTv: List<AndroidTask>) {
        try {
            onTv.forEach { tasks.setHidden(it, true) }
            pause(STOP_MS)
            onTv.forEach { tasks.moveToDisplay(it, TOP_SCREEN) }
            pressHomeOnTopScreen()
            pause(LAUNCHER_MS)
        } finally {
            onTv.forEach { tasks.setHidden(it, false) }
        }
    }

    private companion object {
        const val TOP_SCREEN = 0

        // Peanuts sends its game back to the TV if it's moved while awake.
        const val STOP_MS = 300L

        // Shown before the launcher is in front, the app would wake.
        const val LAUNCHER_MS = 400L
    }
}
