package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.sourceIdOf
import com.joegec.joycon2android.buttonmapping.sourceIdsOf
import com.joegec.joycon2android.ui.components.ExpandableInfoSection
import com.joegec.joycon2android.ui.components.MultiSelectDropdown
import com.joegec.joycon2android.ui.components.WarningTip
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.SectionBg
import com.joegec.joycon2android.ui.theme.TextDim
import com.joegec.joycon2android.ui.theme.TextTitle
import com.joegec.joycon2android.ui.theme.UnsavedText

/** A section on its own panel, its header tapped to show or hide its rows. */
@Composable
internal fun MappingSectionBox(
    section: MappingSection,
    changed: Boolean = false,
    onInfoClick: (() -> Unit)? = null,
    clashing: Boolean = false,
    content: @Composable () -> Unit,
) {
    ExpandableInfoSection(
        section.label(),
        Modifier
            .clip(RoundedCornerShape(Dimens.buttonCorner))
            .background(SectionBg),
        insidePadding = Dimens.mappingSectionPadding,
        onInfoClick = onInfoClick,
        titleColor = changedColor(changed, TextTitle),
        warning = clashing,
    ) {
        Column(
            Modifier.padding(top = Dimens.elementSpacing),
            verticalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
        ) { content() }
    }
}

/** One target and every source bound to it, stored as [targetKey]. A tap listens for a press first; a press, or several held together, replaces them all. */
@Composable
internal fun BindingRow(
    label: String,
    targetKey: String,
    sources: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    description: String? = null,
) {
    val selectedIds = sourceIdsOf(state.mapping[targetKey].orEmpty())
    val chords = selectedIds.mapNotNull { id -> chordLabel(id, sources)?.let { id to it } }
    var listening by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.featureCardTitleGap)) {
            RowLabel(label, state.clashes[targetKey], changedColor(targetKey in state.changes.targets, TextDim))
            description?.let { Text(it, color = TextDim, style = MaterialTheme.typography.bodySmall) }
        }
        MultiSelectDropdown(
            options = sources + chords,
            selectedIds = selectedIds,
            onToggle = { toggled ->
                actions.setMapping(state.body, targetKey, sourceIdOf(selectedIds.toggling(toggled)))
            },
            expanded = picking,
            onExpandedChange = { open -> if (open) listening = true else picking = false },
            modifier = Modifier.weight(1f),
        )
    }
    if (listening) {
        PressToMapDialog(
            targetLabel = label,
            controller = controller,
            side = state.body.side,
            heldSideways = state.heldSideways(targetKey),
            offeredIds = sources.mapTo(mutableSetOf()) { it.first },
            pauseDeviceKeys = actions.setDeviceKeysPaused,
            onPressed = { held ->
                listening = false
                actions.setMapping(state.body, targetKey, MappingSource.heldTogether(held)?.id.orEmpty())
                actions.confirmPress(controller.player)
            },
            onChooseFromList = {
                listening = false
                picking = true
            },
            onDismiss = { listening = false },
        )
    }
}

internal fun changedColor(changed: Boolean, unchanged: Color): Color = if (changed) UnsavedText else unchanged

@Composable
internal fun RowLabel(label: String, clash: String?, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = color, modifier = Modifier.weight(1f, fill = false))
        if (clash != null) WarningTip(clash)
    }
}

internal fun PlayerMappingUiState.anyClashing(targets: List<Pair<String, String>>): Boolean =
    targets.any { (key, _) -> key in clashes }

internal fun PlayerMappingUiState.anyChanged(targets: List<Pair<String, String>>): Boolean =
    targets.any { (key, _) -> key in changes.targets }

/** Null for a single source, which the list already names. */
private fun chordLabel(sourceId: String, sources: List<Pair<String, String>>): String? {
    val parts = (MappingSource.fromId(sourceId) as? MappingSource.Chord)?.parts?.map { it.id } ?: return null
    return sources.filter { (id, _) -> id in parts }.joinToString(" + ") { (_, label) -> label }
}

/** Any source can fire a target, so picking one adds it; picking "None" empties the row. */
private fun List<String>.toggling(sourceId: String): List<String> = when {
    sourceId == MappingOptions.NONE_ID -> emptyList()
    sourceId in this -> this - sourceId
    else -> this + sourceId
}
