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
        val COMMAND = listOf(
            "logcat", "-d", "-v", "threadtime", "-b", "main", "-b", "crash",
            "Joycon2:V", "AndroidRuntime:E", "*:S",
        )
    }
}
