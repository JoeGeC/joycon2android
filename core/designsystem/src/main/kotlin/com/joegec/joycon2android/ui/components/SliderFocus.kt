package com.joegec.joycon2android.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/** A Material slider takes every arrow, so a d-pad could never leave it; up and down move focus on instead. */
fun Modifier.passesVerticalFocus(focusManager: FocusManager): Modifier = onPreviewKeyEvent { event ->
    val direction = when (event.key) {
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        else -> return@onPreviewKeyEvent false
    }
    if (event.type == KeyEventType.KeyDown) focusManager.moveFocus(direction)
    true
}
