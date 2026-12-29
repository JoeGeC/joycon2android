package com.joegec.joycon2android.tvpointer

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvPointerTest {

    private val top = 0
    private val second = 4
    private var tv: Int? = 17
    private var tvShows = 17
    private var mouseOn = top
    private var moveWorks = true
    private var shellSurvives = true
    private val unfinished = FakeUnfinishedMove()
    private val changes = mutableListOf<String>()

    private val tvPointer = TvPointer(
        mouseName = MOUSE,
        screensWithTv = { tv?.let { TvScreens(it, second) } },
        secondScreen = { second },
        unfinishedMove = unfinished,
        runShell = ::run,
    )

    private fun run(script: String): String? {
        if (script == PointerScreens.DUMP) return pointerDump(mouseOn, tvShows)
        changes += script
        if (!shellSurvives) return null
        if (script == move && moveWorks) mouseOn = tvShows
        return "${PointerMoveScript.FINISHED}\n"
    }

    private val move = PointerMoveScript.move(second)
    private val restore = PointerMoveScript.restore(second)

    private fun point() = runBlocking { tvPointer.moveToTv() }

    @Test
    fun `moves once to a TV with its own app`() {
        point()
        point()

        assertEquals(listOf(move), changes)
        assertFalse(unfinished.pending)
    }

    @Test
    fun `leaves a mirroring TV alone`() {
        tvShows = top
        point()

        assertTrue(changes.isEmpty())
    }

    @Test
    fun `does nothing without a TV`() {
        tv = null
        point()

        assertTrue(changes.isEmpty())
    }

    @Test
    fun `moves again after the game relaunches`() {
        point()
        mouseOn = top
        point()

        assertEquals(listOf(move, move), changes)
    }

    @Test
    fun `a move that didn't work waits for the TV to mirror again`() {
        moveWorks = false
        point()
        point()
        assertEquals(1, changes.size)

        tvShows = top
        point()
        tvShows = 17
        point()
        assertEquals(2, changes.size)
    }

    @Test
    fun `a move that didn't work is tried on a replugged TV`() {
        moveWorks = false
        point()
        tv = 18
        tvShows = 18
        point()

        assertEquals(2, changes.size)
    }

    @Test
    fun `an interrupted move is put right before the next one`() {
        shellSurvives = false
        point()
        assertTrue(unfinished.pending)

        shellSurvives = true
        point()
        assertEquals(listOf(move, restore, move), changes)
        assertFalse(unfinished.pending)
    }

    @Test
    fun `recovery restores only after an interrupted move`() = runBlocking {
        tvPointer.recover()
        assertTrue(changes.isEmpty())

        unfinished.pending = true
        tvPointer.recover()
        assertEquals(listOf(restore), changes)
        assertFalse(unfinished.pending)
    }
}
