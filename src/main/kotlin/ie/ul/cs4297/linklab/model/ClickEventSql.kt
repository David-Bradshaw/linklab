package ie.ul.cs4297.linklab.model

import jakarta.persistence.*
import java.time.Instant

/**
 * A click event stored in MySQL — used in Part A to demonstrate
 * the limitations of SQL for high-volume append-only data.
 *
 * WEEK 4 PART A TASK: This entity is already complete.
 * Read it, then run the seeder script to populate it with 50,000 rows.
 *
 * THINK ABOUT before running the seeder:
 *   - What index would you add to support COUNT(*) WHERE code = ?
 *   - What happens to INSERT performance when you add that index?
 *   - What does ALTER TABLE ADD COLUMN do on a table with 50,000 rows?
 *     What would it do on a table with 100,000,000 rows?
 */
@Entity
@Table(
    name = "click_events_sql",
    indexes = [
        // WEEK 4 PART A: try commenting this index out, re-run the seeder,
        // then run the count query and compare performance
        Index(name = "idx_click_events_code", columnList = "code")
    ]
)
class ClickEventSql(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, length = 10)
    val code: String,

    @Column(nullable = false)
    val clickedAt: Instant = Instant.now(),

    // WEEK 4 PART A: after the initial implementation, add this field.
    // In MySQL this requires ALTER TABLE — read the warning in the lab guide.
    // @Column(length = 2)
    // val country: String? = null
)
