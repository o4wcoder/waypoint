package com.fourthwardai.waypoint.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

object WaypointMotion {
    const val STATE_CHANGE_DURATION_MILLIS = 120
    val stateChangeEasing: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

    const val SURFACE_ENTER_DURATION_MILLIS = 220
    val surfaceEnterEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    const val SURFACE_EXIT_DURATION_MILLIS = 150
    val surfaceExitEasing: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
}
