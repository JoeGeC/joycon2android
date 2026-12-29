package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceCaptureTest {

    private val home = MappingSource.Button(JoyconButton.Home)
    private val chat = MappingSource.Button(JoyconButton.Chat)
    private val up = MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP)
    private val left = MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.LEFT)

    private fun captureOf(vararg frames: Set<MappingSource>, before: Set<MappingSource> = emptySet()) =
        frames.fold(SourceCapture(before)) { capture, held -> capture.next(held) }

    @Test
    fun `one button is captured once let go`() {
        assertFalse(captureOf(setOf(home)).released)

        val done = captureOf(setOf(home), emptySet())
        assertTrue(done.released)
        assertEquals(setOf<MappingSource>(home), done.collected)
    }

    @Test
    fun `buttons that overlap are captured together, however they come and go`() {
        val done = captureOf(setOf(home), setOf(home, chat), setOf(chat), emptySet())

        assertTrue(done.released)
        assertEquals(setOf(home, chat), done.collected)
    }

    @Test
    fun `nothing pressed captures nothing`() {
        assertFalse(captureOf(emptySet(), emptySet()).released)
    }

    @Test
    fun `what was held before counts only once pressed again`() {
        assertFalse(captureOf(setOf(home), emptySet(), before = setOf(home)).released)
        assertEquals(setOf(chat), captureOf(setOf(home, chat), setOf(home), before = setOf(home)).collected)
        assertEquals(setOf(home), captureOf(emptySet(), setOf(home), before = setOf(home)).collected)
    }

    @Test
    fun `a stick that rolls keeps its first direction`() {
        val done = captureOf(setOf(up), setOf(left), emptySet())

        assertTrue(done.released)
        assertEquals(setOf<MappingSource>(up), done.collected)
    }
}
