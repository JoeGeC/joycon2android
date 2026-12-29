package com.joegec.joycon2android.diagnostics

import kotlinx.coroutines.CancellationException

/** Reads what only the shell user can see. Null without a shell, or when a command fails. */
internal class DeviceStateReader(private val runShell: suspend (String) -> String?) {

    suspend fun inputDevices(): List<String>? = linesOf(INPUT_DUMP)
        ?.dropWhile { it != DEVICES_HEADING }
        ?.drop(1)
        ?.takeWhile { it.isBlank() || it.startsWith(" ") }
        ?.dropLastWhile { it.isBlank() }
        ?.ifEmpty { null }

    suspend fun systemSettings(): List<String>? = linesOf(SYSTEM_SETTINGS)
        ?.filterNot { line -> SOUND_SETTINGS.any(line::startsWith) }

    private suspend fun linesOf(command: String): List<String>? = try {
        runShell(command)?.takeIf { it.isNotBlank() }?.trimEnd()?.lines()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private companion object {
        // -t in seconds.
        const val INPUT_DUMP = "dumpsys -t 5 input"
        const val SYSTEM_SETTINGS = "settings list system"

        // The rest of the dump names the apps on screen.
        const val DEVICES_HEADING = "Event Hub State:"

        // Their values can name the player's own files.
        val SOUND_SETTINGS = listOf("ringtone", "notification_sound", "alarm_alert")
    }
}
