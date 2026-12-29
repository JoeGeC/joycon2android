package com.joegec.joycon2android.tvpointer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Checks the pointer's screen as the player points, so a relaunch or replug is caught too. */
class TvPointerPolicy(
    private val scope: CoroutineScope,
    private val setting: Flow<Boolean>,
    private val privilegedShellAvailable: Flow<Boolean>,
    private val pointing: Flow<Unit>,
    private val moveToTv: suspend () -> Unit,
    private val recover: suspend () -> Unit,
) {

    fun start() {
        val wanted = combine(setting, privilegedShellAvailable) { on, shellUp -> on && shellUp }
            .stateIn(scope, SharingStarted.Eagerly, false)
        scope.launch { pointing.filter { wanted.value }.collect { moveToTv() } }
        scope.launch { privilegedShellAvailable.distinctUntilChanged().filter { it }.collect { recover() } }
    }
}
