package com.joegec.joycon2android.diagnostics.presentation

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun ProblemReportEvents(events: Flow<ProblemReportEvent>, snackbarHostState: SnackbarHostState) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is ProblemReportEvent.OpenUrl -> uriHandler.openUri(event.url)
                // A snackbar waits until dismissed, so it's launched rather than awaited.
                is ProblemReportEvent.Notice -> launch { snackbarHostState.showSnackbar(context.message(event)) }
            }
        }
    }
}

private fun Context.message(notice: ProblemReportEvent.Notice): String = when (notice) {
    is ProblemReportEvent.Saved -> getString(R.string.problem_report_saved, notice.fileName)
    ProblemReportEvent.SaveFailed -> getString(R.string.problem_report_save_failed)
    ProblemReportEvent.StorageDenied -> getString(R.string.problem_report_storage_denied)
}
