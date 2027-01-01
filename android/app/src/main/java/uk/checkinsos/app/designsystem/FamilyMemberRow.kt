package uk.checkinsos.app.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * A grouped-list row for a family member: avatar, name and how long they have been added, then "Remove".
 * At very large font scales the button moves under the text.
 */
@Composable
fun FamilyMemberRow(id: String, name: String, since: String, canRemove: Boolean, onRemove: () -> Unit) {
    val row = Modifier.fillMaxWidth().heightIn(min = Dimens.primaryButtonHeight).padding(horizontal = Dimens.spacing, vertical = 12.dp)
    if (LocalDensity.current.fontScale >= 1.5f) {
        Column(row) {
            Member(id, name, since)
            RemoveButton(id, name, canRemove, onRemove)
        }
    } else {
        Row(row, verticalAlignment = Alignment.CenterVertically) {
            Member(id, name, since, Modifier.weight(1f))
            RemoveButton(id, name, canRemove, onRemove)
        }
    }
}

@Composable
private fun Member(id: String, name: String, since: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.semantics(mergeDescendants = true) {}.testTag("family.row.$id"),
    ) {
        InitialsAvatar(name)
        Column {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text(since, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
        }
    }
}

@Composable
private fun RemoveButton(id: String, name: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = AppTheme.colors.statusCritical, disabledContentColor = AppTheme.colors.disabledText,
        ),
        modifier = Modifier
            .heightIn(min = Dimens.minTouchTarget)
            .testTag("family.remove.$id")
            .semantics { contentDescription = "Remove $name" },
    ) {
        Text("Remove", style = MaterialTheme.typography.titleMedium)
    }
}
