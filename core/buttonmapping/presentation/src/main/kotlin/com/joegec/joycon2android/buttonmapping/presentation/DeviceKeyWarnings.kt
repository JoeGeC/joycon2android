package com.joegec.joycon2android.buttonmapping.presentation

import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.PointerOptions

/** Android keys need Shizuku only over DSU, as the pad carries them; the keyboard and mouse always do. */
data class DeviceKeyWarnings(
    val androidNeedsShizuku: Boolean = false,
    val keyboardAndMouseNeedShizuku: Boolean = false,
    val voiceTypingNeedsShizuku: Boolean = false,
    val voiceTypingMissing: Boolean = false,
    /** What each held body's controllers can point with; a body no one holds offers everything. */
    val pointerOptions: Map<PlayerBody, PointerOptions> = emptyMap(),
) {
    fun pointerOptionsOf(body: PlayerBody): PointerOptions = pointerOptions[body] ?: PointerOptions.ALL
}
