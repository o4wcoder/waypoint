package com.fourthwardai.waypoint.testing

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class MutableClock(var currentInstant: Instant = Instant.parse("2026-01-01T09:00:00Z")) : Clock() {
    fun advanceBy(duration: Duration) {
        currentInstant += duration
    }

    override fun instant(): Instant = currentInstant

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
