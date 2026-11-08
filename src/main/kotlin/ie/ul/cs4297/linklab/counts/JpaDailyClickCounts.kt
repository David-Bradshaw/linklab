package ie.ul.cs4297.linklab.counts

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// One row per (link code, UTC day). Key = (code, day), so
// "this link over the last N days" is one cheap range read.
// Column is click_day, not day, because DAY is a reserved word in H2.
@Entity
@Table(
    name = "daily_click_counts",
    uniqueConstraints = [UniqueConstraint(columnNames = ["code", "click_day"])]
)
class DailyClickCountRow(
    @Column(nullable = false) var code: String = "",
    @Column(name = "click_day", nullable = false) var day: LocalDate = LocalDate.EPOCH,
    @Column(nullable = false) var clicks: Long = 0,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
)

interface DailyClickCountRowRepository : JpaRepository<DailyClickCountRow, Long> {

    // Plain JPQL increment: portable, so it runs on MySQL and on the
    // pipeline's H2 (a MySQL-only "ON DUPLICATE KEY UPDATE" would not).
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DailyClickCountRow r set r.clicks = r.clicks + 1 where r.code = :code and r.day = :day")
    fun increment(@Param("code") code: String, @Param("day") day: LocalDate): Int

    // Reads only the window, never the whole history.
    fun findByCodeAndDayGreaterThanEqual(code: String, from: LocalDate): List<DailyClickCountRow>
}

@Component
class JpaDailyClickCounts(
    private val rows: DailyClickCountRowRepository,
) : DailyClickCounts {

    // No deduplication: clickId is ignored and DUPLICATE is never returned,
    // which the interface allows. The same click twice counts twice.
    override fun record(clickId: String, code: String, at: Instant): RecordResult {
        val day = at.atZone(ZoneOffset.UTC).toLocalDate() // the click's day, UTC
        return try {
            if (rows.increment(code, day) == 0) {
                // First click of the day for this link: create the row.
                try {
                    rows.saveAndFlush(DailyClickCountRow(code = code, day = day, clicks = 1))
                } catch (e: DataIntegrityViolationException) {
                    // Another click created it at the same moment: just increment.
                    rows.increment(code, day)
                }
            }
            RecordResult.RECORDED
        } catch (e: Exception) {
            // Real failure: report it, don't swallow it. The caller decides.
            RecordResult.FAILED
        }
    }

    override fun countsFor(code: String, days: Int): List<DayCount> {
        val today = Instant.now().atZone(ZoneOffset.UTC).toLocalDate()
        val window = (days - 1 downTo 0).map { today.minusDays(it.toLong()) }
        val held = rows.findByCodeAndDayGreaterThanEqual(code, window.first())
            .associate { it.day to it.clicks }
        return window.map { DayCount(it, held[it] ?: 0L) }
    }
}
