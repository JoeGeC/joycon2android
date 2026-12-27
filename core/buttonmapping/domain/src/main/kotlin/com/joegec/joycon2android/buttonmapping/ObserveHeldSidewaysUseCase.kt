package com.joegec.joycon2android.buttonmapping

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveHeldSidewaysUseCase(
    private val observeControllerMapping: ObserveControllerMappingUseCase,
    private val observeWiiController: ObserveWiiControllerUseCase,
) {
    operator fun invoke(console: Console, body: PlayerBody): Flow<Boolean> =
        combine(observeControllerMapping(console, body), observeWiiController(console, body)) { entries, controller ->
            deviceKeysHeldSideways(console, entries.grip, controller)
        }
}
