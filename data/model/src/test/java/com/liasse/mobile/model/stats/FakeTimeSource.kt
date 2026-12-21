package com.liasse.mobile.model.stats

import com.liasse.mobile.model.time.ITimeSource
import java.time.LocalDate
import java.time.ZoneId

class FakeTimeSource(
    var today: LocalDate = LocalDate.of(2026, 10, 19),
    var now: Long = millis(2026, 10, 19, 18),
) : ITimeSource {
    override fun nowMillis(): Long = now

    override fun zone(): ZoneId = TestZone

    override fun today(): LocalDate = today
}
