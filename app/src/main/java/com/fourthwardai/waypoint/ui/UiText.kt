package com.fourthwardai.waypoint.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** Text a ViewModel hands to the UI: either the user's own words or a string resource resolved at display time. */
sealed interface UiText {
    data class UserText(val text: String) : UiText

    data class StringResource(@StringRes val resId: Int) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.UserText -> text
    is UiText.StringResource -> stringResource(resId)
}
