package com.joegec.joycon2android.androidkeys

import android.content.ComponentName
import android.content.pm.PackageManager
import com.joegec.joycon2android.buttonmapping.VOICE_TYPING_IME
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VoiceTypingAvailability(private val packageManager: PackageManager) {

    private val _installed = MutableStateFlow(isInstalled())
    val installed: StateFlow<Boolean> = _installed.asStateFlow()

    /** Android broadcasts no install to the app, so it calls this when it comes back to the front. */
    fun recheck() {
        _installed.value = isInstalled()
    }

    private fun isInstalled(): Boolean = try {
        packageManager.getServiceInfo(ComponentName.unflattenFromString(VOICE_TYPING_IME)!!, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
