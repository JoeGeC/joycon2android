package com.joegec.joycon2android.buttonmapping

/** Held, it swaps in the voice typing keyboard: docs/virtual-gamepad.md#voice-typing */
const val VOICE_TYPING_KEY = "VOICE_TYPING"

val Map<String, String>.voiceTypingBound: Boolean get() = this[VOICE_TYPING_KEY].orEmpty().toMappingSources().isNotEmpty()

/** Speech Services by Google, which ships [VOICE_TYPING_IME]. */
const val VOICE_TYPING_PACKAGE = "com.google.android.tts"

const val VOICE_TYPING_IME =
    "$VOICE_TYPING_PACKAGE/com.google.android.apps.speech.tts.googletts.settings.asr.voiceime.VoiceInputMethodService"
