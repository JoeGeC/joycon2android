package com.joegec.joycon2android.diagnostics

/** An app reads only its own lines from logcat, earlier processes' included until the buffer wraps. */
internal class AppLogReader(
    private val maxLines: Int = 3_000,
    private val command: List<String> = COMMAND,
) {

    fun recent(): List<String>? = runCatching {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val lines = ArrayDeque<String>()
        process.inputStream.bufferedReader().useLines { all ->
            all.forEach { line ->
                lines.addLast(line)
                if (lines.size > maxLines) lines.removeFirst()
            }
        }
        process.waitFor()
        lines.toList()
    }.getOrNull()

    private companion object {
        val APP_TAGS = listOf(
            "Joycon2",
            "Joycon2Service",
            "ScanTileService",
            "GattOpQueue",
            "GamepadManager",
            "UinputRelay",
            "UhidRelay",
            "UhidOutput",
            "PrivilegedAccess",
            "ShizukuPermission",
            "DsuServer",
            "EmulatorSetup",
            "EmulatorLauncher",
            "EdenDeviceMotionBlocker",
            "ShellAndroidKeyPresser",
            "ShellOutput",
            "TvPointer",
            "HomeFromTv",
        )

        // Other tags in the process, AndroidRuntime's crash included, from warnings up.
        val COMMAND = listOf("logcat", "-d", "-v", "threadtime", "-b", "main", "-b", "crash") +
            APP_TAGS.map { "$it:V" } + "*:W"
    }
}
