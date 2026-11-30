package com.joegec.joycon2android.connection

import com.joegec.joycon2android.model.JoyconInput

/** Why a press is held: docs/protocol.md#link-quality */
internal class PressHold(
    private val minPressMs: Long,
    private val scheduler: OpScheduler,
    private val clock: () -> Long,
    private val publish: (JoyconInput) -> Unit,
) {
    private val pressedSince = HashMap<Long, Long>()
    private var latest = JoyconInput()
    private val republish = Runnable { onReport(latest) }

    @Synchronized
    fun onReport(input: JoyconInput) {
        latest = input
        val now = clock()
        bitsOf(input.buttons).forEach { bit -> pressedSince.putIfAbsent(bit, now) }
        pressedSince.entries.removeAll { (bit, since) -> input.buttons and bit == 0L && now - since >= minPressMs }

        val held = pressedSince.keys.fold(0L) { mask, bit -> mask or bit } and input.buttons.inv()
        scheduler.cancel(republish)
        if (held != 0L) scheduler.postDelayed(republish, minPressMs - (now - earliestHeldSince(held)))
        publish(if (held == 0L) input else input.pressing(input.buttons or held))
    }

    @Synchronized
    fun reset() {
        scheduler.cancel(republish)
        pressedSince.clear()
        latest = JoyconInput()
    }

    private fun earliestHeldSince(held: Long): Long =
        pressedSince.filterKeys { bit -> held and bit != 0L }.values.min()

    private fun JoyconInput.pressing(buttons: Long) =
        copy(buttons = buttons, pressed = PacketParser.decodeButtons(buttons))

    private fun bitsOf(buttons: Long): List<Long> =
        (0 until Long.SIZE_BITS).map { 1L shl it }.filter { bit -> buttons and bit != 0L }
}
