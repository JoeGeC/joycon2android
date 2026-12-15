package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.buttonmapping.VOICE_TYPING_IME
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Holds the voice typing keyboard in while [hold] is on: docs/virtual-gamepad.md#voice-typing */
class VoiceTypingSwitch(
    scope: CoroutineScope,
    private val runShell: suspend (script: String) -> String?,
) {
    private val holds = Channel<Boolean>(Channel.UNLIMITED)
    private var held = false
    private var restoreTo: String? = null

    init {
        scope.launch { for (on in holds) if (on) swapIn() else swapBack() }
    }

    fun hold(on: Boolean) {
        if (on == held) return
        held = on
        holds.trySend(on)
    }

    private suspend fun swapIn() {
        val current = runShell(SWAP_IN)?.trim()
        restoreTo = current?.takeUnless { it.isEmpty() || it == "null" || it == VOICE_TYPING_IME }
    }

    private suspend fun swapBack() {
        val previous = restoreTo ?: return
        restoreTo = null
        runShell("ime set '$previous' >/dev/null")
    }

    private companion object {
        // Prints the keyboard it replaces.
        const val SWAP_IN = "settings get secure default_input_method; " +
            "ime enable '$VOICE_TYPING_IME' >/dev/null; ime set '$VOICE_TYPING_IME' >/dev/null"
    }
}
