package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.PlayerState

/** Every button down and the direction each stick leans furthest past half-way, in the mapping's frame. */
fun PlayerState.heldSources(side: JoyconSide, heldSideways: Boolean): Set<MappingSource> =
    JoyconButton.entries.filter { it.id in pressed }.map(MappingSource::Button).toSet() +
        StickSource.entries.mapNotNull(::leaned).map { it.inMappingFrame(side, heldSideways) }

/** No button down and no stick past where it would press. */
fun PlayerState.pressesNothing(): Boolean = pressed.isEmpty() && StickSource.entries.all { leaned(it) == null }

private fun PlayerState.leaned(stick: StickSource): MappingSource.Stick? =
    MappingSource.directionsOf(stick).filter { it.heldBy(this) }.maxByOrNull { tilt(it.stick, it.direction) }

private fun MappingSource.Stick.inMappingFrame(side: JoyconSide, heldSideways: Boolean): MappingSource.Stick =
    StickDirection.entries
        .map { copy(direction = it) }
        .first { it.hardwareDirection(side, heldSideways) == direction }
