package com.joegec.joycon2android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.joegec.joycon2android.core.designsystem.R
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.WarningBg
import com.joegec.joycon2android.ui.theme.WarningText
import com.joegec.joycon2android.ui.theme.highlightShape

/** A warning icon whose tap floats [text] beneath it, styled as a tip in warning colours. */
@Composable
fun WarningTip(text: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    // The highlight hugs the icon, clear of the label beside it; the tap area stays full size.
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .highlightShape()
            .clickable { open = true }
            .padding(Dimens.iconHighlightPadding),
        contentAlignment = Alignment.Center,
    ) {
        // A bare box round the icon alone, so the popup anchors to the icon whatever pads it.
        Box {
            Icon(
                Icons.Filled.WarningAmber,
                contentDescription = stringResource(R.string.setting_warning),
                tint = WarningText,
                modifier = Modifier.size(Dimens.iconSizeSmall),
            )
            if (open) {
                Popup(
                    popupPositionProvider = BelowEnd,
                    onDismissRequest = { open = false },
                    properties = PopupProperties(focusable = true),
                ) {
                    HintBubble(
                        text,
                        pointerCenterFromEnd = Dimens.iconSizeSmall / 2,
                        modifier = Modifier.widthIn(max = Dimens.warningTipMaxWidth),
                        onClick = { open = false },
                        background = WarningBg,
                        textColor = WarningText,
                    )
                }
            }
        }
    }
}

/** Right edge on the anchor's, just below it, kept on screen. */
private object BelowEnd : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (anchorBounds.right - popupContentSize.width).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        return IntOffset(x, anchorBounds.bottom)
    }
}
