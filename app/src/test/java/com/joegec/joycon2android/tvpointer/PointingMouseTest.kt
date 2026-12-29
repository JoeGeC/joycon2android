package com.joegec.joycon2android.tvpointer

import com.joegec.joycon2android.gamepad.mouse.MouseButton
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.gamepad.mouse.MouseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class PointingMouseTest {

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val pushed = mutableListOf<MouseFrame>()
    private var nowMs = 0L
    private var reports = 0

    private val mouse = PointingMouse(
        object : MouseRepository {
            override val enabled = MutableStateFlow(true)
            override fun enable() = Unit
            override fun disable() = Unit
            override fun push(frame: MouseFrame) {
                pushed += frame
            }
        },
        nowMs = { nowMs },
    )

    init {
        scope.launch { mouse.pointing.collect { reports++ } }
    }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `passes every frame on but reports once a gap`() {
        repeat(3) { mouse.push(MouseFrame(dx = 1)) }
        assertEquals(3, pushed.size)
        assertEquals(1, reports)

        nowMs = PointingMouse.REPORT_GAP_MS
        mouse.push(MouseFrame(buttons = setOf(MouseButton.entries.first())))
        assertEquals(2, reports)
    }

    @Test
    fun `a resting mouse isn't pointing`() {
        mouse.push(MouseFrame())

        assertEquals(1, pushed.size)
        assertEquals(0, reports)
    }
}
