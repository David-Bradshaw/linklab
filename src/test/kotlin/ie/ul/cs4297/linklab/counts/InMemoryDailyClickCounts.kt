package ie.ul.cs4297.linklab.counts

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class InMemoryDailyClickCounts : DailyClickCounts {

    private val counts = mutableMapOf<Pair<String, LocalDate>, Long>()

    override fun record(
        clickId: String,
        code: String,
        at: Instant
    ): RecordResult {
        val day = at.atZone(ZoneOffset.UTC).toLocalDate()
        val key = code to day

        counts[key] = (counts[key] ?: 0L) + 1L

        return RecordResult.RECORDED
    }

    override fun countsFor(
        code: String,
        days: Int
    ): List<DayCount> {
        val today = Instant.now()
            .atZone(ZoneOffset.UTC)
            .toLocalDate()

        val window = (days - 1 downTo 0)
            .map { today.minusDays(it.toLong()) }

        return window.map { day ->
            DayCount(day, counts[code to day] ?: 0L)
        }
    }
}