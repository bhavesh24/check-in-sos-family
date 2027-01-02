package uk.checkinsos.app.feature.aboutme.checkin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.AppTheme
import uk.checkinsos.app.designsystem.ChoiceGrid
import uk.checkinsos.app.designsystem.ChoiceTile
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.PrimaryButton
import uk.checkinsos.app.feature.shared.EventEffect
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing

@Composable
fun CheckInScreen(
    viewModel: CheckInViewModel,
    onBack: () -> Unit,
    onSubmitted: (CheckInResult) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventEffect(viewModel.events) { onSubmitted(it.result) }
    CheckInContent(
        state = state,
        onBack = onBack,
        onPhysical = viewModel::select,
        onMood = viewModel::select,
        onSubmit = viewModel::submit,
    )
}

@Composable
fun CheckInContent(
    state: CheckInUiState,
    onBack: () -> Unit,
    onPhysical: (PhysicalWellbeing) -> Unit,
    onMood: (Mood) -> Unit,
    onSubmit: () -> Unit,
) {
    FlowScreen(
        title = "Check-in",
        onBack = onBack,
        step = state.step,
        totalSteps = state.totalSteps,
        errorMessage = state.errorMessage,
        errorCount = state.errorCount,
        actions = { PrimaryButton("Submit", "checkIn.submit", onClick = onSubmit, enabled = state.canSubmit) },
    ) {
        Section("How do you feel physically?") {
            ChoiceGrid(PhysicalWellbeing.entries) { option, modifier ->
                ChoiceTile(option.title, option.icon, state.physical == option, option.testTag, { onPhysical(option) }, modifier)
            }
        }
        Section("How is your mood?") {
            ChoiceGrid(Mood.entries) { option, modifier ->
                ChoiceTile(option.title, option.icon, state.mood == option, option.testTag, { onMood(option) }, modifier)
            }
        }
    }
}

@Composable
private fun Section(heading: String, options: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.selectableGroup()) {
        Text(
            heading, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text, modifier = Modifier.semantics { heading() },
        )
        options()
    }
}

private val PhysicalWellbeing.icon: ImageVector
    get() = when (this) {
        PhysicalWellbeing.FINE -> Icons.Filled.ThumbUp
        PhysicalWellbeing.GOOD -> Icons.Filled.Star
        PhysicalWellbeing.ILL -> Icons.Filled.Thermostat
        PhysicalWellbeing.VERY_SICK -> Icons.Filled.Bed
    }

private val Mood.icon: ImageVector
    get() = when (this) {
        Mood.HAPPY -> Icons.Filled.WbSunny
        Mood.PLEASANT -> Icons.Filled.WbCloudy
        Mood.ANXIOUS -> Icons.Filled.Thunderstorm
        Mood.DEPRESSED -> Icons.Filled.Umbrella
    }
