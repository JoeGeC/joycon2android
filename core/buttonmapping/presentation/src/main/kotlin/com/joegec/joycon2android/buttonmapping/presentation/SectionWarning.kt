package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.runtime.Composable
import com.joegec.joycon2android.ui.components.SettingWarning
import com.joegec.joycon2android.ui.components.WarningAction

internal data class SectionWarning(val text: String, val action: WarningAction? = null)

@Composable
internal fun SectionWarnings(warnings: List<SectionWarning>) {
    warnings.forEach { SettingWarning(it.text, it.action) }
}
