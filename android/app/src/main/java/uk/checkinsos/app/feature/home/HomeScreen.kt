package uk.checkinsos.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.AppFlow
import uk.checkinsos.app.designsystem.AppTheme
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.RoleCard
import uk.checkinsos.app.feature.shared.EventEffect

@Composable
fun HomeScreen(viewModel: HomeViewModel, onFlowSelected: (AppFlow) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventEffect(viewModel.events) { onFlowSelected(it.flow) }
    HomeContent(state, onSelect = viewModel::select)
}

@Composable
fun HomeContent(state: HomeUiState, onSelect: (AppFlow) -> Unit) {
    FlowScreen(title = "Home", onBack = null) {
        Text(
            "Are you", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text, modifier = Modifier.semantics { heading() },
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.options.forEach { option ->
                RoleCard(
                    title = option.title,
                    description = option.description,
                    icon = option.flow.icon,
                    tint = AppTheme.colors.badge(option.flow),
                    testTag = option.testTag,
                    onClick = { onSelect(option.flow) },
                )
            }
        }
    }
}

private val AppFlow.icon: ImageVector
    get() = when (this) {
        AppFlow.ABOUT_ME -> Icons.Filled.HowToReg
        AppFlow.LOVED_ONES -> Icons.Filled.Groups
    }
