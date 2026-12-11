package com.joegec.joycon2android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape

/** docs/DESIGN.md#highlights */
val HighlightShape: Shape = RoundedCornerShape(Dimens.buttonCorner)

/** Goes just before `clickable`, `selectable` or `toggleable`, so the press and hover highlight is rounded. */
fun Modifier.highlightShape(shape: Shape = HighlightShape): Modifier = clip(shape)
