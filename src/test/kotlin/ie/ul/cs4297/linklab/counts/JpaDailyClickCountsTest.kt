package ie.ul.cs4297.linklab.counts

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

// Store's own check of the real JPA store on the pipeline's H2 database.
// When Proof's DailyClickCountsContract is merged, this class can extend it
// with subject() = store, so both implementations pass the same tests.
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaDailyClickCounts::class)
class JpaDailyClickCountsTest {

    @Autowired lateinit var store: JpaDailyClickCounts

    private fun fresh() = UUID.randomUUID().toString()

    @Test
    fun `a click lands today, empty days are zeros, other codes see nothing`() {
        val code = "t${fresh()}"
        assertEquals(RecordResult.RECORDED, store.record("c${fresh()}", code, Instant.now()))

        val week = store.countsFor(code, 7)
        assertEquals(7, week.size)
        assertEquals(1L, week.last().clicks)
        assertEquals(0L, week.first().clicks)
        assertEquals(0L, store.countsFor("u${fresh()}", 7).last().clicks)
    }

    @Test
    fun `two clicks on the same day add up in one row`() {
        val code = "t${fresh()}"
        store.record("c${fresh()}", code, Instant.now())
        store.record("c${fresh()}", code, Instant.now())
        assertEquals(2L, store.countsFor(code, 1).single().clicks)
    }

    @Test
    fun `clicks either side of UTC midnight land on different days`() {
        val code = "t${fresh()}"
        val midnight = Instant.now().atZone(ZoneOffset.UTC).toLocalDate()
            .atStartOfDay(ZoneOffset.UTC).toInstant()
        store.record("c${fresh()}", code, midnight.minus(30, ChronoUnit.MINUTES))
        store.record("c${fresh()}", code, midnight.plus(30, ChronoUnit.MINUTES))

        val two = store.countsFor(code, 2)
        assertEquals(listOf(1L, 1L), two.map { it.clicks })
    }

    @Test
    fun `window is oldest first and ends today`() {
        val today = Instant.now().atZone(ZoneOffset.UTC).toLocalDate()
        val days = store.countsFor("t${fresh()}", 3).map { it.day }
        assertEquals(listOf(today.minusDays(2), today.minusDays(1), today), days)
    }
}
