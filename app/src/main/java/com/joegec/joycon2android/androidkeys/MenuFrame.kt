package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.model.AppUiState

/** [state] is what menu controls leave for everything else. */
data class MenuFrame(val state: AppUiState, val keyboard: KeyboardFrame)
