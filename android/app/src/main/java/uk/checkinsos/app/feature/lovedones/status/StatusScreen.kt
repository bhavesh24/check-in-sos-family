package uk.checkinsos.app.feature.lovedones.status

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.AppTheme
import uk.checkinsos.app.designsystem.Dimens
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.ScoreNumeral
import uk.checkinsos.app.designsystem.ScoreRing
import uk.checkinsos.app.designsystem.ScoreTrendChart
import uk.checkinsos.app.designsystem.SecondaryButton
import uk.checkinsos.app.feature.shared.EventEffect
import uk.checkinsos.app.feature.shared.LoadOnAppear

@Composable
fun StatusScreen(
    viewModel: StatusViewModel,
    onBack: () -> Unit,
    onTimeline: (String) -> Unit,
    onUnlinked: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoadOnAppear(viewModel::load)
    EventEffect(viewModel.events) {
        when (it) {
            is StatusViewModel.Event.OpenTimeline -> onTimeline(it.personId)
            StatusViewModel.Event.Unlinked -> onUnlinked()
        }
    }
    StatusContent(
        state,
        onBack,
        onTimeline = viewModel::openTimeline,
        onRetry = viewModel::load,
        onMissedAfter = viewModel::setMissedAfter,
        onStop = viewModel::askToStop,
        onConfirmStop = viewModel::confirmStop,
        onCancelStop = viewModel::cancelStop,
    )
}

@Composable
fun StatusContent(
    state: StatusUiState,
    onBack: () -> Unit,
    onTimeline: () -> Unit,
    onRetry: () -> Unit,
    onMissedAfter: (Int) -> Unit,
    onStop: () -> Unit,
    onConfirmStop: () -> Unit,
    onCancelStop: () -> Unit,
) {
    val colors = AppTheme.colors
    FlowScreen(
        title = state.title,
        onBack = onBack,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        errorCount = state.errorCount,
        onRetry = onRetry.takeIf { state.canRetry },
        actions = { SecondaryButton("Timeline", "status.timeline", onClick = onTimeline, enabled = !state.isBusy) },
    ) {
        if (state.status == null) return@FlowScreen
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(state.scoreCaption, style = MaterialTheme.typography.titleMedium, color = colors.secondaryText)
            val score = state.score
            val band = state.band
            if (score != null && band != null) ScoreRing(score, band, "status.score", ringSize = 160.dp) else ScoreNumeral(null, "status.score")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("status.lastCheckIn"),
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                Text(state.lastCheckInText, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
            }
        }
        if (state.showsTrend) {
            Section(state.trendTitle) {
                ScoreTrendChart(
                    state.history, state.trendAccessibilityText, "status.trend",
                    Modifier.background(colors.surfaceTint, RoundedCornerShape(Dimens.cornerRadius + 4.dp)).padding(Dimens.spacing),
                )
            }
        }
        MissedAfter(state, onMissedAfter)
        TextButton(
            onClick = onStop,
            enabled = !state.isBusy,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.statusCritical, disabledContentColor = colors.disabledText),
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.minTouchTarget).testTag("status.stopFollowing"),
        ) {
            Text("Stop following", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
    if (state.isConfirmingStop) {
        AlertDialog(
            onDismissRequest = onCancelStop,
            title = { Text(state.stopTitle) },
            text = { Text(state.stopMessage) },
            confirmButton = {
                TextButton(
                    onClick = onConfirmStop,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.statusCritical),
                    modifier = Modifier.testTag("status.confirmStop"),
                ) { Text("Stop following") }
            },
            dismissButton = {
                TextButton(onClick = onCancelStop, modifier = Modifier.testTag("status.cancelStop")) { Text("Cancel") }
            },
        )
    }
}

/** "Tell me if they don't check in for", with the hours to choose from in a menu. */
@Composable
private fun MissedAfter(state: StatusUiState, onChoose: (Int) -> Unit) {
    val colors = AppTheme.colors
    var isOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceTint, RoundedCornerShape(Dimens.cornerRadius + 4.dp))
                .clickable(enabled = !state.isBusy, role = Role.DropdownList) { isOpen = true }
                .testTag("status.missedAfter")
                .heightIn(min = Dimens.primaryButtonHeight)
                .padding(horizontal = Dimens.spacing, vertical = 12.dp),
        ) {
            val valueColor = if (state.isBusy) colors.disabledText else colors.primary
            Text(state.missedAfterTitle, style = MaterialTheme.typography.bodyLarge, color = colors.text, modifier = Modifier.weight(1f))
            Text(state.missedAfterText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = valueColor)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = valueColor)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            StatusUiState.MISSED_AFTER_CHOICES.forEach { hours ->
                val isChosen = hours == state.missedAfterHours
                DropdownMenuItem(
                    text = { Text(StatusUiState.hoursText(hours)) },
                    trailingIcon = { if (isChosen) Icon(Icons.Filled.Check, contentDescription = null) },
                    onClick = {
                        isOpen = false
                        onChoose(hours)
                    },
                    modifier = Modifier.testTag("status.missedAfter.$hours").semantics { selected = isChosen },
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.text, modifier = Modifier.semantics { heading() },
        )
        content()
    }
}
