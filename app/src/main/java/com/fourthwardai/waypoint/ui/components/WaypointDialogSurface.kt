package com.fourthwardai.waypoint.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fourthwardai.waypoint.ui.theme.WaypointSpacing

/** The card a Waypoint dialog draws its title and content on, as the design system's modal-standard component. */
@Composable
fun WaypointDialogSurface(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = DialogShadowElevation,
    ) {
        Column(
            modifier = Modifier.padding(WaypointSpacing.gutterXl),
            verticalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterLg),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

/** A dialog's Cancel and confirm buttons, right-aligned, with the confirm button in the primary color. */
@Composable
fun DialogCancelAndConfirmButtons(
    cancelLabel: String,
    confirmLabel: String,
    isCancelEnabled: Boolean,
    isConfirmEnabled: Boolean,
    onCancelClick: () -> Unit,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterSm, Alignment.End),
    ) {
        Button(
            onClick = onCancelClick,
            enabled = isCancelEnabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            contentPadding = PaddingValues(horizontal = WaypointSpacing.gutterLg, vertical = WaypointSpacing.gutterSm),
        ) {
            Text(cancelLabel, style = MaterialTheme.typography.labelLarge)
        }
        Button(
            onClick = onConfirmClick,
            enabled = isConfirmEnabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = WaypointSpacing.gutterXl, vertical = WaypointSpacing.gutterSm),
        ) {
            Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private val DialogShadowElevation = 6.dp
