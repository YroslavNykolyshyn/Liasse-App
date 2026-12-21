package com.liasse.mobile.model.time

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

interface ITimeSource {
    fun nowMillis(): Long

    fun zone(): ZoneId

    fun today(): LocalDate
}

class SystemTimeSource @Inject constructor(
    private val clock: Clock,
) : ITimeSource {
    override fun nowMillis(): Long = clock.millis()

    override fun zone(): ZoneId = ZoneId.systemDefault()

    override fun today(): LocalDate = LocalDate.now(clock.withZone(zone()))
}
