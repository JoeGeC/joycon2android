package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.PlayerState

/** Every chord a player's mapping binds, in the hardware's own axes: docs/virtual-gamepad.md#chords */
data class PlayerChords(
    val chords: List<MappingSource.Chord> = emptyList(),
    private val carrierIds: Map<String, String> = emptyMap(),
    /** Buttons that reach the pad as a carrier does, and would fire its chord's target. */
    private val shadowedIds: Set<String> = emptySet(),
) {
    /** [state] with each held chord's carrier pressed, for a game the app set up. */
    fun carriedBy(state: PlayerState): PlayerState =
        if (carrierIds.isEmpty()) state
        else state.withoutPressed(shadowedIds).withPressed(state.heldChords.mapNotNullTo(mutableSetOf(), carrierIds::get))

    companion object {
        fun of(entries: Map<String, String>, console: Console, side: JoyconSide, controller: WiiController): PlayerChords {
            val single = entries.isSingleJoycon(console, side)
            val gameSideways = gameHeldSideways(console, entries.grip, controller, single)
            val deviceKeysSideways = deviceKeysHeldSideways(console, entries.grip, controller)
            val carriers = entries.chordCarriers(console, side)
            val carried = carriers.values.mapTo(mutableSetOf()) { it.emittedFor(side, single) }
            return PlayerChords(
                chords = entries.flatMap { (target, value) ->
                    val sideways = if (target in DEVICE_KEY_TARGETS) deviceKeysSideways else gameSideways
                    value.toMappingSources().filterIsInstance<MappingSource.Chord>().map { it.inHardwareAxes(side, sideways) }
                }.distinct(),
                carrierIds = carriers.entries.associate { (chord, button) -> chord.inHardwareAxes(side, gameSideways).id to button.id },
                shadowedIds = if (carriers.isEmpty()) emptySet()
                else JoyconButton.entries.filter { it.emittedFor(side, single) in carried }.mapTo(mutableSetOf()) { it.id },
            )
        }
    }
}
