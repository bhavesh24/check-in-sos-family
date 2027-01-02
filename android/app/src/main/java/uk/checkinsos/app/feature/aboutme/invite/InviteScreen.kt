package uk.checkinsos.app.feature.aboutme.invite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.VerbatimTtsAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withAnnotation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.AppTheme
import uk.checkinsos.app.designsystem.BodyText
import uk.checkinsos.app.designsystem.Dimens
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.PrimaryButton
import uk.checkinsos.app.designsystem.SecondaryButton
import uk.checkinsos.app.feature.shared.LoadOnAppear

@Composable
fun InviteScreen(viewModel: InviteViewModel, onBack: () -> Unit, onShare: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoadOnAppear(viewModel::load)
    InviteContent(state, onBack, onRetry = viewModel::load, onShare = { onShare(state.shareText) }, onAnother = viewModel::makeAnother)
}

@Composable
fun InviteContent(state: InviteUiState, onBack: () -> Unit, onRetry: () -> Unit, onShare: () -> Unit, onAnother: () -> Unit) {
    val colors = AppTheme.colors
    FlowScreen(
        title = "Invite family",
        onBack = onBack,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        errorCount = state.errorCount,
        onRetry = onRetry.takeIf { state.canRetry },
        actions = {
            PrimaryButton("Share code", "invite.share", onClick = onShare, enabled = state.canUseButtons)
            SecondaryButton("Make another code", "invite.another", onClick = onAnother, enabled = state.canUseButtons)
        },
    ) {
        BodyText("Give this code to one family member. They enter it in their app to follow you.")
        val code = state.code ?: return@FlowScreen
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceTint, RoundedCornerShape(Dimens.cornerRadius + 4.dp))
                .padding(Dimens.spacing),
        ) {
            Text(
                // Read out one character at a time.
                buildAnnotatedString { withAnnotation(VerbatimTtsAnnotation(code)) { append(code) } },
                fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace,
                color = colors.primary, textAlign = TextAlign.Center, modifier = Modifier.testTag("invite.code"),
            )
            Text(
                state.expiresText, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText,
                textAlign = TextAlign.Center, modifier = Modifier.testTag("invite.expires"),
            )
        }
    }
}
