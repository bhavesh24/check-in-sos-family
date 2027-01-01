package uk.checkinsos.app.feature.aboutme.score

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.BodyText
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.MessageText
import uk.checkinsos.app.designsystem.PrimaryButton
import uk.checkinsos.app.designsystem.ScoreRing
import uk.checkinsos.app.designsystem.SecondaryButton
import uk.checkinsos.app.feature.shared.EventEffect

@Composable
fun ScoreScreen(viewModel: ScoreViewModel, onBack: () -> Unit, onAddFamily: () -> Unit, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventEffect(viewModel.events) {
        when (it) {
            ScoreViewModel.Event.Done -> onDone()
            ScoreViewModel.Event.AddFamily -> onAddFamily()
        }
    }
    ScoreContent(state, onBack, onAddFamily = viewModel::addFamily, onDone = viewModel::done)
}

@Composable
fun ScoreContent(state: ScoreUiState, onBack: () -> Unit, onAddFamily: () -> Unit, onDone: () -> Unit) {
    FlowScreen(
        title = "Score",
        onBack = onBack,
        step = state.step,
        totalSteps = state.totalSteps,
        actions = {
            if (state.showsNoFamily) SecondaryButton("Add family", "score.addFamily", onClick = onAddFamily)
            PrimaryButton("Done", "score.done", onClick = onDone)
        },
    ) {
        ScoreRing(state.score, state.band, "score.value", Modifier.padding(vertical = 24.dp))
        if (state.showsReassurance) Message(state.reassuranceText, "score.reassurance")
        if (state.showsFamilyNotified) Message(state.notificationText, "score.familyNotified")
        if (state.showsNoFamily) Message(state.noFamilyText, "score.noFamily")
        state.urgentHelpText?.let {
            BodyText(it, Modifier.fillMaxWidth(), testTag = "score.urgentHelp", textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Message(text: String, testTag: String) =
    MessageText(text, Modifier.fillMaxWidth(), testTag = testTag, textAlign = TextAlign.Center)
