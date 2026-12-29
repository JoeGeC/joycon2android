package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton

private val EMULATORS_SET_UP = setOf(Console.GAMECUBE, Console.WIIMOTE_NUNCHUK, Console.SWITCH_PRO)

// Home would leave the game unread, and not every output has a name for GR or C. DSU has none for GL, so it's last.
private val CANDIDATES = listOf(
    JoyconButton.LS, JoyconButton.RS, JoyconButton.Capture, JoyconButton.Minus, JoyconButton.Plus,
    JoyconButton.L, JoyconButton.R, JoyconButton.ZL, JoyconButton.ZR,
    JoyconButton.X, JoyconButton.Y, JoyconButton.A, JoyconButton.B,
    JoyconButton.Up, JoyconButton.Down, JoyconButton.Left, JoyconButton.Right, JoyconButton.GL,
)

/**
 * The button that stands in for each chord bound to a game's own target, one the mapping leaves free:
 * docs/virtual-gamepad.md#chords. Setup and play must agree, so it depends on the mapping alone.
 */
internal fun Map<String, String>.chordCarriers(console: Console, side: JoyconSide): Map<MappingSource.Chord, JoyconButton> {
    if (console !in EMULATORS_SET_UP) return emptyMap()
    val gameSources = filterKeys { it !in DEVICE_KEY_TARGETS }.values.flatMap { it.toMappingSources() }
    val chords = gameSources.filterIsInstance<MappingSource.Chord>().distinct().sortedBy { it.id }
    if (chords.isEmpty()) return emptyMap()
    val single = isSingleJoycon(console, side)
    val taken = gameSources.filterIsInstance<MappingSource.Button>().mapNotNull { it.button.emittedFor(side, single) }.toSet()
    val free = CANDIDATES.filter { button -> button.emittedFor(side, single).let { it != null && it !in taken } }
        .distinctBy { it.emittedFor(side, single) }
    return chords.zip(free).toMap()
}

/** As an emulator's config is written: each chord as its carrier, or unbound if none was free. */
fun Map<String, String>.withChordsCarried(console: Console, side: JoyconSide): Map<String, String> {
    val carriers = chordCarriers(console, side)
    if (carriers.isEmpty()) return this
    return mapValues { (target, value) ->
        val sources = value.toMappingSources()
        if (target in DEVICE_KEY_TARGETS || sources.none { it is MappingSource.Chord }) value
        else sources.mapNotNull { if (it is MappingSource.Chord) carriers[it]?.let(MappingSource::Button) else it }.toSourceId()
    }
}
