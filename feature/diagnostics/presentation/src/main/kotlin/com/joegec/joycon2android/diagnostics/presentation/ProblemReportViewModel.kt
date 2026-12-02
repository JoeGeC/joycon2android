package com.joegec.joycon2android.diagnostics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joegec.joycon2android.diagnostics.GetNewIssueUrlUseCase
import com.joegec.joycon2android.diagnostics.NeedsStoragePermissionUseCase
import com.joegec.joycon2android.diagnostics.SaveProblemReportUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProblemReportViewModel(
    needsStoragePermission: NeedsStoragePermissionUseCase,
    private val saveProblemReport: SaveProblemReportUseCase,
    private val getNewIssueUrl: GetNewIssueUrlUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ProblemReportState(needsStoragePermission = needsStoragePermission()))
    val state: StateFlow<ProblemReportState> = _state.asStateFlow()

    private val _events = Channel<ProblemReportEvent>(Channel.BUFFERED)
    val events: Flow<ProblemReportEvent> = _events.receiveAsFlow()

    fun downloadLogs() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val fileName = saveProblemReport()
                _events.send(fileName?.let(ProblemReportEvent::Saved) ?: ProblemReportEvent.SaveFailed)
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun storageDenied() {
        _events.trySend(ProblemReportEvent.StorageDenied)
    }

    fun openNewIssue() {
        viewModelScope.launch { _events.send(ProblemReportEvent.OpenUrl(getNewIssueUrl())) }
    }
}
