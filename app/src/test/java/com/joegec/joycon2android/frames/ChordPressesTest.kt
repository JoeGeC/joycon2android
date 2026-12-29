package com.joegec.joycon2android.frames

import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.StickDirection
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconButton.A
import com.joegec.joycon2android.model.JoyconButton.Chat
import com.joegec.joycon2android.model.JoyconButton.Home
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordPressesTest {

    private var now = 0L
    private val presses = ChordPresses { now }
    private val homeChat = chord(Home, Chat)

    private fun chord(vararg buttons: JoyconButton) = MappingSource.Chord(buttons.map(MappingSource::Button).toSet())

    private fun frame(vararg pressed: JoyconButton, chords: List<MappingSource.Chord> = listOf(homeChat), after: Long = 10, stickY: Int = 2048): PlayerState {
        now += after
        val input = JoyconInput(pressed = pressed.map { it.id }.toSet(), stickY = stickY)
        return presses.resolve(PlayerState(PlayerNumber.P1, right = ConnectedJoycon("r", Side.RIGHT, "R", input = input)), chords)
    }

    private fun assertFrame(frame: PlayerState, pressed: Set<JoyconButton> = emptySet(), chords: Set<MappingSource.Chord> = emptySet()) {
        assertEquals(pressed.map { it.id }.toSet(), frame.pressed)
        assertEquals(chords.map { it.id }.toSet(), frame.heldChords)
    }

    @Test
    fun `buttons pressed a moment apart fire the chord and never act alone`() {
        assertFrame(frame(Home))
        assertFrame(frame(Home, Chat), chords = setOf(homeChat))
        assertFrame(frame(Chat))
        assertFrame(frame())
    }

    @Test
    fun `a button held alone acts after the wait, others at once`() {
        assertFrame(frame(Home, A), pressed = setOf(A))
        assertFrame(frame(Home, A, after = 50), pressed = setOf(Home, A))
    }

    @Test
    fun `a button tapped within the wait still acts`() {
        frame(Home)

        assertFrame(frame(), pressed = setOf(Home))
        assertFrame(frame())
    }

    @Test
    fun `a button already acting alone lets go once the chord is whole`() {
        frame(Home)
        assertFrame(frame(Home, after = 500), pressed = setOf(Home))
        assertFrame(frame(Home, Chat), chords = setOf(homeChat))
    }

    @Test
    fun `holding one button and tapping the other fires each time`() {
        frame(Home, Chat)
        assertFrame(frame(Home, after = 500))
        assertFrame(frame(Home, Chat), chords = setOf(homeChat))
    }

    @Test
    fun `a chord inside a longer one gives way to it, and stays quiet as it's let go`() {
        val longer = chord(Home, Chat, A)
        val both = listOf(homeChat, longer)

        assertFrame(frame(Home, Chat, chords = both), chords = setOf(homeChat))
        assertFrame(frame(Home, Chat, A, chords = both), chords = setOf(longer))
        assertFrame(frame(Home, Chat, chords = both))
    }

    @Test
    fun `a stick in a chord moves as ever until the chord is whole`() {
        val withStick = MappingSource.Chord(
            setOf(MappingSource.Button(Home), MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.UP)),
        )

        assertEquals(4000, frame(chords = listOf(withStick), stickY = 4000).rightStickY)
        val whole = frame(Home, chords = listOf(withStick), stickY = 4000)
        assertEquals(2048, whole.rightStickY)
        assertFrame(whole, chords = setOf(withStick))
    }
}
