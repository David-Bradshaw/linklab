package ie.ul.cs4297.linklab.kafka

import ie.ul.cs4297.linklab.repository.OutboxEventRepository
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service

/**
 * OPTIONAL TASK 3 — Outbox pattern poller.
 *
 * Reads rows from outbox_events where publishedAt is null, publishes each
 * one to Kafka, then marks it published. Runs on a schedule instead of
 * inline with the write, which is what makes the guarantee work: the
 * business transaction (MySQL write + outbox row, same transaction) can
 * never partially fail, and this poller can retry publishing indefinitely
 * without ever losing an event.
 *
 * TASK:
 *   1. Add findByPublishedAtIsNull() to OutboxEventRepository (see its TODO).
 *   2. In poll(), for each unpublished row: deserialize payload back into
 *      the right event type (you decided the shape when you wrote it —
 *      eventType tells you which), kafkaTemplate.send(...) it, then set
 *      publishedAt = Instant.now() and save the row.
 *   3. Change @Scheduled's fixedDelay below to something reasonable (e.g.
 *      5 seconds) once implemented — it's set to an hour so this silently
 *      does nothing until you're ready, the same way StreamProcessor is.
 *   4. Somewhere upstream (e.g. LinkService.shorten()), start writing to
 *      the outbox table in the same transaction as the MySQL save, instead
 *      of calling linkCreatedProducer.publish() directly.
 *
 * THINK ABOUT:
 *   - What stops the poller from publishing the same row twice if it
 *     crashes between "send to Kafka" and "mark published"? (Hint: this is
 *     why consumers should be idempotent — re-processing the same
 *     link-created event twice should be harmless.)
 *   - How would you clean up old published rows so the table doesn't grow
 *     forever?
 *   - Compare this to the synchronous approach in LinkService.shorten()
 *     today. What's the tradeoff — is "guaranteed but delayed by up to one
 *     poll interval" always better than "immediate but can be lost"?
 */
@Service
class OutboxPoller(
    private val outboxEventRepository: OutboxEventRepository,
    private val kafkaTemplate: KafkaTemplate<String, Any>
) {
    private val log = LoggerFactory.getLogger(OutboxPoller::class.java)

    @Scheduled(fixedDelay = 3_600_000) // runs every hour — effectively disabled until implemented
    fun poll() {
        // Optional Task 3: implement outbox polling here
        // See class-level comment for the full plan
    }
}
