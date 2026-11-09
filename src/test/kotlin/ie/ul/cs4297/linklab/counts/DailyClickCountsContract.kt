package ie.ul.cs4297.linklab.counts

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset

abstract class DailyClickCountsContract {

    abstract fun subject(): DailyClickCounts

    @Test
    fun `empty days are zeros and today is last`() {
        val s = subject()
        val tag = UUID.randomUUID().toString()

        val result = s.record("c$tag", "t$tag", Instant.now())
        assertEquals(RecordResult.RECORDED, result)

        val week = s.countsFor("t$tag", 7)

        assertEquals(7, week.size)
        assertEquals(1L, week.last().clicks)
        assertEquals(0L, week.first().clicks)

        // A different link must not see these clicks.
        assertEquals(
            0L,
            s.countsFor("u$tag", 7).last().clicks
        )
    }

    @Test
    fun `link with no clicks returns all zeros`() {
        val s = subject()
        val code = UUID.randomUUID().toString()

        val result = s.countsFor(code, 7)

        assertEquals(7, result.size)
        assertEquals(List(7) { 0L }, result.map { it.clicks })
    }

    @Test
    fun `days are returned oldest first`() {
        val s = subject()
        val code = UUID.randomUUID().toString()

        val today = LocalDate.now(ZoneOffset.UTC)

        val result = s.countsFor(code, 5)

        val expectedDates = (4 downTo 0).map {
            today.minusDays(it.toLong())
        }

        assertEquals(expectedDates, result.map { it.day })
    }

    @Test
    fun `clicks across UTC midnight go to different days`() {
        val s = subject()
        val code = UUID.randomUUID().toString()

        val today = LocalDate.now(ZoneOffset.UTC)
        val yesterday = today.minusDays(1)

        val beforeMidnight = yesterday
            .atTime(23, 30)
            .toInstant(ZoneOffset.UTC)

        val afterMidnight = today
            .atTime(0, 30)
            .toInstant(ZoneOffset.UTC)

        s.record("click1-${UUID.randomUUID()}", code, beforeMidnight)
        s.record("click2-${UUID.randomUUID()}", code, afterMidnight)

        val result = s.countsFor(code, 2)

        assertEquals(yesterday, result[0].day)
        assertEquals(1L, result[0].clicks)

        assertEquals(today, result[1].day)
        assertEquals(1L, result[1].clicks)
    }
}