package com.joegec.joycon2android.gamepad

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.ObserveControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.PlayerBody
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class ObserveUnreadHomeUseCase(private val observeControllerMapping: ObserveControllerMappingUseCase) {
    operator fun invoke(console: Console, bodies: List<PlayerBody>): Flow<UnreadHome> =
        if (console !in UnreadHome.CONSOLES || bodies.isEmpty()) {
            flowOf(UnreadHome.NONE)
        } else {
            combine(bodies.map { observe(console, it) }) { unread -> UnreadHome(console, unread.filterNotNull().toSet()) }
        }

    private fun observe(console: Console, body: PlayerBody) =
        observeControllerMapping(console, body).map { mapping ->
            body.player.takeUnless { UnreadHome.readsHome(console, mapping, body.side) }
        }
}
