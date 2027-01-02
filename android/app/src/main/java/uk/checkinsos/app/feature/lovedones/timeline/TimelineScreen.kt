package uk.checkinsos.app.feature.lovedones.timeline

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.ErrorBanner
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.MessageText
import uk.checkinsos.app.designsystem.SecondaryButton
import uk.checkinsos.app.designsystem.TimelineRow
import uk.checkinsos.app.designsystem.scrolledToOnError
import uk.checkinsos.app.feature.shared.EventEffect
import uk.checkinsos.app.feature.shared.LoadOnAppear

@Composable
fun TimelineScreen(viewModel: TimelineViewModel, onBack: () -> Unit, onUnlinked: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoadOnAppear(viewModel::load)
    EventEffect(viewModel.events) {
        when (it) {
            TimelineViewModel.Event.Unlinked -> onUnlinked()
        }
    }
    TimelineContent(state, onBack, onEarlier = viewModel::showEarlier, onRetry = viewModel::load)
}

@Composable
fun TimelineContent(state: TimelineUiState, onBack: () -> Unit, onEarlier: () -> Unit, onRetry: () -> Unit) {
    FlowScreen(
        title = "Timeline",
        onBack = onBack,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage.takeIf { state.canRetry },
        errorCount = state.errorCount,
        onRetry = onRetry,
        opensAtEnd = true,
    ) {
        if (state.isEmpty) MessageText(state.emptyText, testTag = "timeline.empty")
        if (state.canShowEarlier) {
            SecondaryButton("Show earlier", "timeline.earlier", onClick = onEarlier, enabled = !state.isLoadingEarlier)
            if (!state.canRetry) state.errorMessage?.let { ErrorBanner(it, Modifier.scrolledToOnError(state.errorCount)) }
        }
        Column {
            state.rows.forEach { row ->
                TimelineRow(
                    row.title, row.time, row.kind, row.testTag,
                    isFirst = row.index == 0, isLast = row.index == state.rows.lastIndex,
                )
            }
        }
    }
}
