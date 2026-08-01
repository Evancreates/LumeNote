package com.lumenote.app.core.time

import java.time.Instant
import java.time.ZoneId

interface LumeClock {
    fun now(): Instant

    fun zoneId(): ZoneId
}

object SystemLumeClock : LumeClock {
    override fun now(): Instant = Instant.now()

    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}
