package uk.checkinsos.app.feature.aboutme.myfamily

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.AppTheme
import uk.checkinsos.app.designsystem.BodyText
import uk.checkinsos.app.designsystem.FamilyMemberRow
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.GroupedList
import uk.checkinsos.app.designsystem.MessageText
import uk.checkinsos.app.designsystem.PrimaryButton
import uk.checkinsos.app.feature.shared.EventEffect
import uk.checkinsos.app.feature.shared.LoadOnAppear

@Composable
fun MyFamilyScreen(viewModel: MyFamilyViewModel, onBack: () -> Unit, onInvite: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoadOnAppear(viewModel::load)
    EventEffect(viewModel.events) { onInvite() }
    MyFamilyContent(
        state,
        onBack,
        onRetry = viewModel::load,
        onRemove = viewModel::askToRemove,
        onConfirmRemove = viewModel::confirmRemove,
        onCancelRemove = viewModel::cancelRemove,
        onInvite = viewModel::invite,
    )
}

@Composable
fun MyFamilyContent(
    state: MyFamilyUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onRemove: (String) -> Unit,
    onConfirmRemove: () -> Unit,
    onCancelRemove: () -> Unit,
    onInvite: () -> Unit,
) {
    FlowScreen(
        title = "My family",
        onBack = onBack,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        errorCount = state.errorCount,
        onRetry = onRetry.takeIf { state.canRetry },
        actions = { PrimaryButton("Invite family", "family.invite", onClick = onInvite, enabled = !state.isRemoving) },
    ) {
        BodyText("These people are told if your score is low or you miss a check-in. They can see your scores, but not your answers.")
        if (state.isEmpty) MessageText(state.emptyText, testTag = "family.empty")
        GroupedList(state.family) { member ->
            FamilyMemberRow(member.id, member.name, member.since, canRemove = !state.isRemoving) { onRemove(member.id) }
        }
    }
    if (state.memberToRemove != null) {
        AlertDialog(
            onDismissRequest = onCancelRemove,
            title = { Text(state.removeTitle) },
            text = { Text(state.removeMessage) },
            confirmButton = {
                TextButton(
                    onClick = onConfirmRemove,
                    colors = ButtonDefaults.textButtonColors(contentColor = AppTheme.colors.statusCritical),
                    modifier = Modifier.testTag("family.confirmRemove"),
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = onCancelRemove, modifier = Modifier.testTag("family.cancelRemove")) { Text("Cancel") }
            },
        )
    }
}
