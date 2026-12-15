package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.PlayerNumber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** How each player whose mapping on any of the consoles uses the Joy-Con mouse moves its pointer. */
class ObserveJoyconMouseSetupsUseCase(private val observeControllerMapping: ObserveControllerMappingUseCase) {
    operator fun invoke(consoles: Set<Console>, bodies: List<PlayerBody>): Flow<Map<PlayerNumber, JoyconMouseSetup>> {
        val mappings = consoles.flatMap { console -> bodies.map { console to it } }
        if (mappings.isEmpty()) return flowOf(emptyMap())
        return combine(
            mappings.map { (console, body) ->
                observeControllerMapping(console, body).map { entries ->
                    if (entries.joyconMouse(console)) body.player to entries.mouseSetup() else null
                }
            },
        ) { setups -> setups.filterNotNull().toMap() }
    }
}

private fun Map<String, String>.mouseSetup() = JoyconMouseSetup(
    held = heldPointer,
    desk = deskMouse,
    speedPercent = pointerSpeedPercent,
    stick = pointerStickChoice,
)
