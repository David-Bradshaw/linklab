package ie.ul.cs4297.linklab.counts

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals

class InMemoryCountsTest : DailyClickCountsContract() {

    override fun subject(): DailyClickCounts {
        return InMemoryDailyClickCounts()
    }

    @Test
    fun `demonstrate duplicate click behaviour`() {
        val store = subject()
        val code = UUID.randomUUID().toString()
        val clickId = UUID.randomUUID().toString()
        val timestamp = Instant.now()

        store.record(clickId, code, timestamp)
        store.record(clickId, code, timestamp)

        val count = store.countsFor(code, 1).last().clicks

        // Our in-memory implementation does not deduplicate.
        assertEquals(2L, count)
    }
}