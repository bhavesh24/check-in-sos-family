package uk.checkinsos.app.feature.lovedones.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.GroupedList
import uk.checkinsos.app.designsystem.MessageText
import uk.checkinsos.app.designsystem.PersonRow
import uk.checkinsos.app.designsystem.PrimaryButton
import uk.checkinsos.app.feature.shared.EventEffect
import uk.checkinsos.app.feature.shared.LoadOnAppear

@Composable
fun LovedOnesScreen(viewModel: LovedOnesViewModel, onBack: () -> Unit, onAdd: () -> Unit, onSelect: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoadOnAppear(viewModel::load)
    EventEffect(viewModel.events) {
        when (it) {
            is LovedOnesViewModel.Event.OpenStatus -> onSelect(it.personId)
            LovedOnesViewModel.Event.Add -> onAdd()
        }
    }
    LovedOnesContent(state, onBack, onSelect = viewModel::select, onAdd = viewModel::add, onRetry = viewModel::load)
}

@Composable
fun LovedOnesContent(state: LovedOnesUiState, onBack: () -> Unit, onSelect: (String) -> Unit, onAdd: () -> Unit, onRetry: () -> Unit) {
    FlowScreen(
        title = "Loved ones",
        onBack = onBack,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        errorCount = state.errorCount,
        onRetry = onRetry,
        actions = { PrimaryButton("Add a loved one", "lovedOnes.add", onClick = onAdd) },
    ) {
        if (state.isEmpty) MessageText(state.emptyText, testTag = "lovedOnes.empty")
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
