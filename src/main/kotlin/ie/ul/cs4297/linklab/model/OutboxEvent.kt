package ie.ul.cs4297.linklab.model

import jakarta.persistence.*
import java.time.Instant

/**
 * OPTIONAL TASK 3 — Outbox pattern for guaranteed delivery.
 *
 * Today, LinkService.shorten() does two separate operations: save the link
 * to MySQL, then publish a Kafka event. If the process crashes between
 * those two steps, the link exists in MySQL but the event is never
 * published — ElasticSearch and the leaderboard silently never find out.
 *
 * The outbox pattern fixes this by writing the event to this table in the
 * SAME database transaction as the business write (MySQL guarantees both
 * rows commit together or neither does). A separate poller (see
 * OutboxPoller) then reads unpublished rows and actually publishes them to
 * Kafka, marking them published once that succeeds. Delivery is
 * guaranteed because the event can never be lost between "decided to
 * publish" and "actually published" — worst case, the poller retries an
 * already-published event.
 *
 * See OutboxPoller for the implementation task.
 */
@Entity
@Table(name = "outbox_events")
class OutboxEvent(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, length = 50)
    val eventType: String,

    @Column(nullable = false, length = 4000)
    val payload: String,

    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),

    // var, not val — OutboxPoller sets this once the event is actually
    // published, then re-saves the row.
    @Column
    var publishedAt: Instant? = null
)
