package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.buttonmapping.VOICE_TYPING_IME
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTypingSwitchTest {

    private val gboard = "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME"
    private val scripts = mutableListOf<String>()
    private var currentKeyboard: String? = gboard

    private val switch = VoiceTypingSwitch(CoroutineScope(Dispatchers.Unconfined)) { script ->
        scripts += script
        currentKeyboard
    }

    @Test
    fun `holding swaps in voice typing and releasing puts the keyboard back`() {
        switch.hold(true)
        switch.hold(false)

        assertEquals(2, scripts.size)
        assertTrue(scripts[0].contains("ime set '$VOICE_TYPING_IME'"))
        assertEquals("ime set '$gboard' >/dev/null", scripts[1])
    }

    @Test
    fun `a hold across frames swaps once`() {
        switch.hold(true)
        switch.hold(true)
        switch.hold(false)
        switch.hold(false)

        assertEquals(2, scripts.size)
    }

    @Test
    fun `release restores nothing when voice typing was already the keyboard`() {
        currentKeyboard = VOICE_TYPING_IME

        switch.hold(true)
        switch.hold(false)

        assertEquals(1, scripts.size)
    }

    @Test
    fun `release restores nothing without a shell`() {
        currentKeyboard = null

        switch.hold(true)
        switch.hold(false)

        assertEquals(1, scripts.size)
    }
}
