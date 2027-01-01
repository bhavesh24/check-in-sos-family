package uk.checkinsos.app.feature.lovedones.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.AppTheme
import uk.checkinsos.app.designsystem.BodyText
import uk.checkinsos.app.designsystem.ErrorBanner
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.PrimaryButton
import uk.checkinsos.app.designsystem.scrolledToOnError
import uk.checkinsos.app.feature.shared.EventEffect

@Composable
fun AddLovedOneScreen(viewModel: AddLovedOneViewModel, onBack: () -> Unit, onFollowed: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventEffect(viewModel.events) { onFollowed(it.personId) }
    AddLovedOneContent(state, onBack, onCode = viewModel::setCode, onSubmit = viewModel::submit)
}

@Composable
fun AddLovedOneContent(state: AddLovedOneUiState, onBack: () -> Unit, onCode: (String) -> Unit, onSubmit: () -> Unit) {
    val colors = AppTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide() // it could cover the error
        onSubmit()
    }
    FlowScreen(
        title = "Add a loved one",
        onBack = onBack,
        errorMessage = state.errorMessage,
        errorCount = state.errorCount,
        actions = { PrimaryButton("Add", "redeem.submit", onClick = submit, enabled = state.canSubmit) },
    ) {
        BodyText("Ask them to open My family and tap Invite family.")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.code,
                onValueChange = onCode,
                label = { Text("Code") },
                singleLine = true,
                isError = state.codeError != null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.text, unfocusedTextColor = colors.text, errorTextColor = colors.text,
                    focusedBorderColor = colors.primary, unfocusedBorderColor = colors.secondaryText, errorBorderColor = colors.statusCritical,
                    focusedLabelColor = colors.primary, unfocusedLabelColor = colors.secondaryText, errorLabelColor = colors.statusCritical,
                    cursorColor = colors.primary,
                ),
                modifier = Modifier.fillMaxWidth().testTag("redeem.code"),
            )
            state.codeError?.let { ErrorBanner(it, Modifier.scrolledToOnError(state.errorCount), testTag = "redeem.error") }
        }
    }
}
