package com.fourthwardai.waypoint.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun WaypointTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (isDarkTheme) WaypointDarkColorScheme else WaypointLightColorScheme,
        typography = WaypointTypography,
        shapes = WaypointShapes,
        content = content,
    )
}
