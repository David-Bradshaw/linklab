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

// one row per link per day
// called click_day because "day" breaks on H2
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

    // normal JPQL so it works on H2 in the pipeline too
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DailyClickCountRow r set r.clicks = r.clicks + 1 where r.code = :code and r.day = :day")
    fun increment(@Param("code") code: String, @Param("day") day: LocalDate): Int

    fun findByCodeAndDayGreaterThanEqual(code: String, from: LocalDate): List<DailyClickCountRow>
}

@Component
class JpaDailyClickCounts(
    private val rows: DailyClickCountRowRepository,
) : DailyClickCounts {

    // not deduplicating, so clickId isn't used
    override fun record(clickId: String, code: String, at: Instant): RecordResult {
        val day = at.atZone(ZoneOffset.UTC).toLocalDate()
        return try {
            if (rows.increment(code, day) == 0) {
                // first click that day, make the row
                try {
                    rows.saveAndFlush(DailyClickCountRow(code = code, day = day, clicks = 1))
                } catch (e: DataIntegrityViolationException) {
                    // row got made at the same time, just add 1
                    rows.increment(code, day)
                }
            }
            RecordResult.RECORDED
        } catch (e: Exception) {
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