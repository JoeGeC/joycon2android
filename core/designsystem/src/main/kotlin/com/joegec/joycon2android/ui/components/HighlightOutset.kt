package com.joegec.joycon2android.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.offset

/**
 * Grows what follows (a highlight, a touch target) by [horizontal] and [vertical] on every side while
 * taking only the original size in the layout, so the room around it doesn't change.
 */
fun Modifier.highlightOutset(horizontal: Dp, vertical: Dp): Modifier = layout { measurable, constraints ->
    val h = horizontal.roundToPx()
    val v = vertical.roundToPx()
    val placeable = measurable.measure(constraints.offset(2 * h, 2 * v))
    val width = constraints.constrainWidth(placeable.width - 2 * h)
    val height = constraints.constrainHeight(placeable.height - 2 * v)
    layout(width, height) { placeable.place(-h, -v) }
}
