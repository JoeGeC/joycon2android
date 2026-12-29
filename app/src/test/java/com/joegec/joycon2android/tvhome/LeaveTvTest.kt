package com.joegec.joycon2android.tvhome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaveTvTest {

    private val tv = 17
    private val steps = mutableListOf<String>()
    private var moveFails = false

    private val launcher = task(1, display = 0, pkg = "launcher", home = true)
    private val game = task(2, display = tv, pkg = "game")
    private val companion = task(3, display = 0, pkg = "game")
    private var running = listOf(game, companion, launcher)

    private val leaveTv = LeaveTv(
        tasks = object : AndroidTasks {
            override fun all() = running
            override fun setHidden(task: AndroidTask, hidden: Boolean) {
                steps += (if (hidden) "hide " else "show ") + task.id
            }
            override fun moveToDisplay(task: AndroidTask, displayId: Int) {
                check(!moveFails)
                steps += "move ${task.id} to $displayId"
            }
        },
        pressHomeOnTopScreen = { steps += "home" },
        pause = { steps += "pause" },
    )

    private fun task(id: Int, display: Int, pkg: String, home: Boolean = false, visible: Boolean = true) =
        AndroidTask(id, display, visible, home, fullscreen = true, packageName = pkg, token = Unit)

    @Test
    fun `the TV's app sleeps before it moves and shows only behind the launcher`() {
        assertEquals(listOf("game"), leaveTv.leave(tv))

        assertEquals(listOf("hide 2", "pause", "move 2 to 0", "home", "pause", "show 2"), steps)
    }

    @Test
    fun `a mirroring TV is left alone`() {
        running = listOf(companion, launcher)
        leaveTv.leave(tv)

        assertTrue(steps.isEmpty())
    }

    @Test
    fun `the launcher's own page on the TV is left alone`() {
        running = listOf(task(4, display = tv, pkg = "launcher"), launcher)
        leaveTv.leave(tv)

        assertTrue(steps.isEmpty())
    }

    @Test
    fun `an app that can't be moved is shown again`() {
        moveFails = true
        assertThrows(IllegalStateException::class.java) { leaveTv.leave(tv) }

        assertEquals("show 2", steps.last())
    }

    @Test
    fun `recovery shows only hidden apps`() {
        running = listOf(task(2, display = tv, pkg = "game", visible = false), companion, launcher)
        leaveTv.recover()

        assertEquals(listOf("show 2"), steps)
    }
}
