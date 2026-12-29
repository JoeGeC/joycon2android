package com.joegec.joycon2android.tvpointer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class TvPointerPolicyTest {

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val setting = MutableStateFlow(true)
    private val shellAvailable = MutableStateFlow(true)
    private val pointing = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var moves = 0
    private var recoveries = 0

    init {
        TvPointerPolicy(scope, setting, shellAvailable, pointing, { moves++ }, { recoveries++ }).start()
    }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `pointing moves the pointer only with the setting and a shell`() {
        pointing.tryEmit(Unit)
        assertEquals(1, moves)

        setting.value = false
        pointing.tryEmit(Unit)
        setting.value = true
        shellAvailable.value = false
        pointing.tryEmit(Unit)
        assertEquals(1, moves)
    }

    @Test
    fun `recovers whenever the shell comes up, even with the setting off`() {
        setting.value = false
        shellAvailable.value = false
        shellAvailable.value = true

        assertEquals(2, recoveries)
    }
}
