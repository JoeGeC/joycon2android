package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.buttonmapping.preset.MappingPresets
import com.joegec.joycon2android.buttonmapping.target.GameCubeButton
import com.joegec.joycon2android.buttonmapping.target.SwitchProButton
import com.joegec.joycon2android.model.AndroidKey
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ChordTest {

    private val home = MappingSource.Button(JoyconButton.Home)
    private val chat = MappingSource.Button(JoyconButton.Chat)
    private val homeAndChat = MappingSource.Chord(setOf(home, chat))

    private fun right(vararg pressed: JoyconButton) = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(pressed = pressed.map { it.id }.toSet())),
    )

    @Test
    fun `a chord's id reads back as the same chord, whatever order it was pressed in`() {
        assertEquals(homeAndChat, MappingSource.fromId(homeAndChat.id))
        assertEquals(homeAndChat.id, MappingSource.Chord(setOf(chat, home)).id)
    }

    @Test
    fun `a chord sits beside other sources of one target`() {
        val a = MappingSource.Button(JoyconButton.A)

        assertEquals(listOf(a, homeAndChat), listOf(a, homeAndChat).toSourceId().toMappingSources())
    }

    @Test
    fun `a chord with a button no longer recognised binds nothing`() {
        assertNull(MappingSource.fromId("Home+Gone"))
    }

    @Test
    fun `one source held is no chord`() {
        assertEquals(home, MappingSource.heldTogether(setOf(home)))
    }

    @Test
    fun `a key bound to a chord fires on it alone, and takes it from the game`() {
        val back = mapOf(AndroidKey.BACK.targetKey to homeAndChat.id).androidKeyBindings()
        val held = right().copy(heldChords = setOf(homeAndChat.id))

        assertEquals(setOf(AndroidKey.BACK), back.heldKeys(held))
        assertEquals(emptySet<AndroidKey>(), back.heldKeys(right(JoyconButton.Home)))
        assertEquals(emptySet<String>(), back.withheldFrom(held).heldChords)
    }

    @Test
    fun `an Android key takes no chord with a stick in it`() {
        val withStick = MappingSource.Chord(setOf(home, MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.UP)))

        assertEquals(emptyMap<AndroidKey, Any>(), mapOf(AndroidKey.BACK.targetKey to withStick.id).androidKeyBindings().sources)
    }

    @Test
    fun `any one button of every layout can become a chord, carried by a button nothing else in the game uses`() {
        for (console in listOf(Console.GAMECUBE, Console.WIIMOTE_NUNCHUK, Console.SWITCH_PRO)) for (side in JoyconSide.entries) {
            val entries = MappingPresets.default(console).entries(side)
            val targets = entries.filter { (key, value) -> key !in DEVICE_KEY_TARGETS && value.toMappingSources().size == 1 }.keys
            for (target in targets) {
                val mapped = entries + (target to homeAndChat.id)
                val single = mapped.isSingleJoycon(console, side)
                val carried = mapped.withChordsCarried(console, side)
                val carrier = (carried.getValue(target).toMappingSources().singleOrNull() as? MappingSource.Button)?.button?.emittedFor(side, single)
                val others = (carried - target).filterKeys { it !in DEVICE_KEY_TARGETS }.values.flatMap { it.toMappingSources() }
                    .filterIsInstance<MappingSource.Button>().map { it.button.emittedFor(side, single) }

                assertNotNull("$console $side $target", carrier)
                assertEquals("$console $side $target", false, carrier in others)
            }
        }
    }

    @Test
    fun `an Android key's chord needs no carrier`() {
        val entries = mapOf(AndroidKey.BACK.targetKey to homeAndChat.id)

        assertEquals(entries, entries.withChordsCarried(Console.SWITCH_PRO, JoyconSide.GAMECUBE))
    }

    @Test
    fun `a held chord presses the carrier its emulator was set up with`() {
        val entries = MappingPresets.default(Console.SWITCH_PRO).entries(JoyconSide.DUAL) + (SwitchProButton.LStickClick.name to homeAndChat.id)
        val written = entries.withChordsCarried(Console.SWITCH_PRO, JoyconSide.DUAL)
            .getValue(SwitchProButton.LStickClick.name).toMappingSources().single() as MappingSource.Button
        val chords = PlayerChords.of(entries, Console.SWITCH_PRO, JoyconSide.DUAL, WiiController.REMOTE)
        val pair = right().copy(left = ConnectedJoycon("l", Side.LEFT, "L"))

        assertEquals(setOf(written.button.id), chords.carriedBy(pair.copy(heldChords = setOf(homeAndChat.id))).pressed)
    }

    @Test
    fun `pressing the carrier's own button doesn't fire the chord`() {
        val entries = mapOf(GameCubeButton.Z.name to homeAndChat.id)
        val carrier = entries.withChordsCarried(Console.GAMECUBE, JoyconSide.RIGHT)
            .getValue(GameCubeButton.Z.name).toMappingSources().single() as MappingSource.Button
        val chords = PlayerChords.of(entries, Console.GAMECUBE, JoyconSide.RIGHT, WiiController.REMOTE)
        val sameOnThePad = JoyconSide.RIGHT.physicalButtons().filter { it.emittedFor(JoyconSide.RIGHT) == carrier.button.emittedFor(JoyconSide.RIGHT) }

        assertEquals(emptySet<String>(), chords.carriedBy(right(*sameOnThePad.toTypedArray())).pressed)
    }

    @Test
    fun `a sideways Joy-Con's chord is found in the hardware's own axes`() {
        val up = MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.UP)
        val entries = mapOf(GameCubeButton.Z.name to MappingSource.Chord(setOf(home, up)).id)

        assertEquals(
            listOf(MappingSource.Chord(setOf(home, up.copy(direction = up.hardwareDirection(JoyconSide.RIGHT, heldSideways = true))))),
            PlayerChords.of(entries, Console.GAMECUBE, JoyconSide.RIGHT, WiiController.REMOTE).chords,
        )
    }
}
