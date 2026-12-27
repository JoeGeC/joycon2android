package com.joegec.joycon2android.connection

/** Spots a packet id that counts reports instead of milliseconds: docs/protocol.md#counter-packet-ids */
internal class PacketCounterDetector {
    private var lastPacketId = NO_REPORT
    private var singleSteps = 0

    var isCounter = false
        private set

    fun onReport(packetId: Int) {
        if (isCounter) return
        if (lastPacketId != NO_REPORT) {
            singleSteps = if (counterSteps(lastPacketId, packetId) == 1) singleSteps + 1 else 0
        }
        lastPacketId = packetId
        isCounter = singleSteps >= STEPS_TO_DETECT
    }

    companion object {
        private const val NO_REPORT = -1
        private const val COUNTER_MASK = 0xFF
        private const val STEPS_TO_DETECT = 8

        fun counterSteps(from: Int, to: Int): Int = (to - from) and COUNTER_MASK
    }
}
