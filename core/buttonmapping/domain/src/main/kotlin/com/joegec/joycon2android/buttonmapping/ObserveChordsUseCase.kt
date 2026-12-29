package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.PlayerNumber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

class ObserveChordsUseCase(
    private val observeControllerMapping: ObserveControllerMappingUseCase,
    private val observeWiiController: ObserveWiiControllerUseCase,
) {
    operator fun invoke(console: Console, bodies: List<PlayerBody>): Flow<Map<PlayerNumber, PlayerChords>> =
        if (bodies.isEmpty()) flowOf(emptyMap())
        else combine(bodies.map { observe(console, it) }) { it.toMap() }

    private fun observe(console: Console, body: PlayerBody): Flow<Pair<PlayerNumber, PlayerChords>> =
        combine(observeControllerMapping(console, body), observeWiiController(console, body)) { entries, controller ->
            body.player to PlayerChords.of(entries, console, body.side, controller)
        }
}
