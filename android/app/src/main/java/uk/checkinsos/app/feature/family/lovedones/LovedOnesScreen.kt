package uk.checkinsos.app.feature.family.lovedones

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.GroupedList
import uk.checkinsos.app.designsystem.PersonRow
import uk.checkinsos.app.feature.shared.EventEffect

@Composable
fun LovedOnesScreen(viewModel: LovedOnesViewModel, onBack: () -> Unit, onSelect: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    EventEffect(viewModel.events) { onSelect(it.personId) }
    LovedOnesContent(state, onBack, onSelect = viewModel::select, onRetry = viewModel::load)
}

@Composable
fun LovedOnesContent(state: LovedOnesUiState, onBack: () -> Unit, onSelect: (String) -> Unit, onRetry: () -> Unit) {
    FlowScreen(
        title = "Your loved ones",
        onBack = onBack,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        onRetry = onRetry,
    ) {
        GroupedList(state.lovedOnes) { person ->
            PersonRow(
                name = person.name,
                score = person.lastCheckIn?.score,
                testTag = "lovedOnes.row.${person.id}",
                subtitle = state.subtitle(person),
                onClick = { onSelect(person.id) },
            )
        }
    }
}
