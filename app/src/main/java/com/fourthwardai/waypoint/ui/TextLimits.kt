package com.fourthwardai.waypoint.ui

/** Caps the text at [maxChars] without splitting an emoji's surrogate pair. */
fun String.truncatedToChars(maxChars: Int): String {
    if (length <= maxChars) return this
    val endIndex = if (this[maxChars - 1].isHighSurrogate()) maxChars - 1 else maxChars
    return substring(0, endIndex)
}
