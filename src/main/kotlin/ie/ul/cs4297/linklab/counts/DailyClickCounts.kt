package ie.ul.cs4297.linklab.counts

import java.time.Instant
import java.time.LocalDate

enum class RecordResult { RECORDED, DUPLICATE, FAILED }

interface DailyClickCounts {
    // Use the click's event time, in UTC, rather than the consumer's current time.
    // The caller owns FAILED handling. Deduplication is optional.
    fun record(clickId: String, code: String, at: Instant): RecordResult

    // Caller validates 1..90. Exactly days entries, oldest first, today last,
    // with missing UTC days filled with zero. Only read the requested window.
    fun countsFor(code: String, days: Int): List<DayCount>
}

data class DayCount(val day: LocalDate, val clicks: Long)
