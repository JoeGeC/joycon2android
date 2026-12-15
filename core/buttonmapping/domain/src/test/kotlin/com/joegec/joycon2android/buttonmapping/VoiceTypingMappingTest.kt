package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTypingMappingTest {

    @Test
    fun `voice typing fires on any of its buttons and ignores stick directions`() {
        val entries = mapOf(VOICE_TYPING_KEY to "Chat|ZL|LEFT_STICK_UP")

        assertEquals(
            mapOf(VOICE_TYPING_KEY to listOf(MappingSource.Button(JoyconButton.Chat), MappingSource.Button(JoyconButton.ZL))),
            entries.voiceTypingBindings().sources,
        )
    }

    @Test
    fun `unbound voice typing binds nothing`() {
        assertEquals(emptyMap<String, List<MappingSource>>(), mapOf(VOICE_TYPING_KEY to "").voiceTypingBindings().sources)
    }

    @Test
    fun `voice typing survives a grip switch like the other device keys`() {
        assertTrue(VOICE_TYPING_KEY in DEVICE_KEY_TARGETS)
    }

    @Test
    fun `voice typing is bound only while a button is picked`() {
        assertTrue(mapOf(VOICE_TYPING_KEY to "Chat").voiceTypingBound)
        assertFalse(mapOf(VOICE_TYPING_KEY to "").voiceTypingBound)
        assertFalse(emptyMap<String, String>().voiceTypingBound)
    }
}
