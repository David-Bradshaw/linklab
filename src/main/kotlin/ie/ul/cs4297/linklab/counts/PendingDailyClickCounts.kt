package ie.ul.cs4297.linklab.counts

import org.springframework.stereotype.Service
import java.time.Instant

// Shared scaffold only. Store replaces this bean with the real implementation.
// The in-memory reference lives exclusively in test sources.
@Service
class PendingDailyClickCounts : DailyClickCounts {
    override fun record(clickId: String, code: String, at: Instant): RecordResult =
        TODO("Store slice: persist the daily increment")

    override fun countsFor(code: String, days: Int): List<DayCount> =
        TODO("Store slice: query and zero-fill the UTC window")
}
