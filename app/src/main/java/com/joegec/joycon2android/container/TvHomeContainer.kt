package com.joegec.joycon2android.container

import android.content.Context
import com.joegec.joycon2android.tvhome.HomeFromTv
import com.joegec.joycon2android.tvpointer.AynScreens
import com.joegec.joycon2android.tvpointer.UnfinishedMoveDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

class TvHomeContainer(
    appContext: Context,
    private val scope: CoroutineScope,
    privilegedShellAvailable: Flow<Boolean>,
    runShell: suspend (script: String) -> String?,
) {
    private val screens = AynScreens(appContext)
    private val homeFromTv = HomeFromTv(
        apk = appContext.packageCodePath,
        tvDisplay = { screens.withTv()?.tv },
        unfinished = UnfinishedMoveDataStore(appContext, "leave_tv_pending"),
        runShell = runShell,
    )

    init {
        scope.launch { privilegedShellAvailable.distinctUntilChanged().filter { it }.collect { homeFromTv.recover() } }
    }

    fun onHome() {
        scope.launch { homeFromTv.onHome() }
    }
}
