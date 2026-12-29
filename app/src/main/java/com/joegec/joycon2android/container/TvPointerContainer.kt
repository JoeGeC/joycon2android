package com.joegec.joycon2android.container

import android.content.Context
import com.joegec.joycon2android.gamepad.mouse.MouseDescriptor
import com.joegec.joycon2android.tvpointer.AynScreens
import com.joegec.joycon2android.tvpointer.TvPointer
import com.joegec.joycon2android.tvpointer.TvPointerPolicy
import com.joegec.joycon2android.tvpointer.UnfinishedMoveDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

class TvPointerContainer(
    appContext: Context,
    scope: CoroutineScope,
    setting: Flow<Boolean>,
    privilegedShellAvailable: Flow<Boolean>,
    pointing: Flow<Unit>,
    runShell: suspend (script: String) -> String?,
) {
    private val screens = AynScreens(appContext)
    private val tvPointer = TvPointer(
        mouseName = MouseDescriptor.device.name,
        screensWithTv = screens::withTv,
        secondScreen = screens::second,
        unfinishedMove = UnfinishedMoveDataStore(appContext, "move_pending"),
        runShell = runShell,
    )
    private val policy = TvPointerPolicy(
        scope = scope,
        setting = setting,
        privilegedShellAvailable = privilegedShellAvailable,
        pointing = pointing,
        moveToTv = tvPointer::moveToTv,
        recover = tvPointer::recover,
    ).also { it.start() }

    fun isAvailable(): Boolean = screens.second() != null
}
