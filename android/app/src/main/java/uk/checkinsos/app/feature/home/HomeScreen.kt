package uk.checkinsos.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.checkinsos.app.designsystem.AppTheme
import uk.checkinsos.app.designsystem.FlowScreen
import uk.checkinsos.app.designsystem.RoleCard
import uk.checkinsos.app.feature.shared.EventEffect

@Composable
fun HomeScreen(viewModel: HomeViewModel, onCardSelected: (HomeCard) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventEffect(viewModel.events) { onCardSelected(it.card) }
    HomeContent(state, onSelect = viewModel::select)
}

@Composable
fun HomeContent(state: HomeUiState, onSelect: (HomeCard) -> Unit) {
    FlowScreen(title = "Home", onBack = null) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.options.forEach { option ->
                RoleCard(
                    title = option.title,
                    description = option.description,
                    icon = option.card.icon,
                    tint = AppTheme.colors.badge(option.card.flow),
                    testTag = option.testTag,
                    onClick = { onSelect(option.card) },
                )
            }
        }
    }
}

private val HomeCard.icon: ImageVector
    get() = when (this) {
        HomeCard.CHECK_IN -> Icons.Filled.HowToReg
        HomeCard.FAMILY -> Icons.Filled.Groups
        HomeCard.LOVED_ONES -> Icons.Filled.Favorite
    }
