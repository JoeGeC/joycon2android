package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.buttonmapping.preset.AndroidGripLayouts
import kotlinx.coroutines.flow.first

/** An Android game on a shipped layout moves to the new grip's; a player's own bindings stay as they are. */
class SetGripUseCase(
    private val observeControllerMapping: ObserveControllerMappingUseCase,
    private val repository: ControllerMappingRepository,
) {
    suspend operator fun invoke(console: Console, body: PlayerBody, grip: Grip) {
        if (console == Console.ANDROID && moveShippedLayout(body, grip)) return
        repository.set(console, body, GRIP_KEY, gripEntry(grip))
    }

    private suspend fun moveShippedLayout(body: PlayerBody, grip: Grip): Boolean {
        val current = observeControllerMapping(Console.ANDROID, body).first()
        val kept = current.filterKeys { it in DEVICE_KEY_TARGETS || it == RUMBLE_PERCENT_KEY }
        val layout = AndroidGripLayouts.moved(current - kept.keys, body.side, grip) ?: return false
        repository.replace(Console.ANDROID, body, MappingLayouts.entriesOf(Console.ANDROID, body.side, layout) + kept)
        return true
    }
}
