package com.joegec.joycon2android.tvpointer

/** The display the pointer is [on], and those with content of their own: a mirroring TV isn't one. */
data class PointerScreens(val on: Int?, val withContent: Set<Int>) {

    companion object {
        private val DEVICE = Regex("""^ {2}Device -?\d+: (.*)$""")
        private val DEVICE_DISPLAY = Regex("""^ {6}DisplayId: (\d+)""")
        private val VIEWPORT = Regex("""Viewport [A-Z]+: displayId=(\d+)""")

        /** Prints only the lines [parse] reads. */
        const val DUMP = "dumpsys -t 5 input | grep -E '^  Device |^      DisplayId:|Viewport [A-Z]+: displayId='"

        fun parse(dump: String, mouseName: String): PointerScreens {
            var device: String? = null
            var on: Int? = null
            val withContent = mutableSetOf<Int>()
            dump.lineSequence().forEach { line ->
                DEVICE.find(line)?.let { device = it.groupValues[1].trim() }
                VIEWPORT.find(line)?.let { withContent += it.groupValues[1].toInt() }
                if (device == mouseName) DEVICE_DISPLAY.find(line)?.let { on = it.groupValues[1].toInt() }
            }
            return PointerScreens(on, withContent)
        }
    }
}
