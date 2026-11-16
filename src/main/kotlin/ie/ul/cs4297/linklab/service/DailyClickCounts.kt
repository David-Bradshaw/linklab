package ie.ul.cs4297.linklab.service

import java.time.Instant
import java.time.LocalDate

/** This is a placeholder of a class that store implements which records clicks */
enum class RecordResult { RECORDED, DUPLICATE, FAILED }

interface DailyClickCounts {
    fun record(clickId: String, code: String, at: Instant): RecordResult
    fun countsFor(code: String, days: Int): List<DayCount>
}

data class DayCount(val day: LocalDate, val clicks: Long)