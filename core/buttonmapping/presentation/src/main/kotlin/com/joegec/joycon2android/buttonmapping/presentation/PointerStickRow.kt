package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.POINTER_STICK_KEY
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.buttonmapping.pointerStickChoice
import com.joegec.joycon2android.buttonmapping.pointerStickEntry
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.components.DropdownOption
import com.joegec.joycon2android.ui.components.OptionDropdown
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextDim

@Composable
internal fun PointerStickRow(state: PlayerMappingUiState, actions: MappingActions) {
    val selected = state.mapping.pointerStickChoice
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowLabel(
            stringResource(R.string.mouse_pointer_stick),
            state.clashes[POINTER_STICK_KEY],
            changedColor(POINTER_STICK_KEY in state.changes.targets, TextDim),
            Modifier.weight(1f),
        )
        OptionDropdown(
            options = StickSource.entries.map { DropdownOption(pointerStickEntry(it), it.label()) },
            selectedId = pointerStickEntry(selected),
            label = selected.label(),
            onSelect = { actions.setMapping(state.body, POINTER_STICK_KEY, it) },
            modifier = Modifier.weight(1f),
        )
    }
}
