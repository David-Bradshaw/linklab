package ie.ul.cs4297.linklab.controller

import ie.ul.cs4297.linklab.kafka.ConsumerLagService
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

/**
 * Endpoints for the Week 6 optional tasks.
 *
 * Kept separate from OptionalController, which covers a different,
 * unrelated set of "Optional Task 1/2/3" from Week 4 (leaderboard,
 * concurrency, DynamoDB streams) — two independently-numbered optional
 * task lists exist across weeks, so this file is named after Kafka
 * specifically to avoid confusing the two.
 *
 * OPTIONAL TASK 1 — Consumer lag monitoring
 *   GET /api/optional/kafka/lag/{groupId}
 *   See ConsumerLagService for the implementation TODO.
 *
 * OPTIONAL TASK 2 — Dead letter queue
 *   No endpoint — see KafkaTopics (DLQ topic names) and KafkaDlqConfig
 *   (error handler wiring).
 *
 * OPTIONAL TASK 3 — Outbox pattern
 *   See OutboxEvent, OutboxEventRepository and OutboxPoller.
 */
@RestController
@RequestMapping("/api/optional/kafka")
class KafkaOptionalController(private val consumerLagService: ConsumerLagService) {

    /**
     * Consumer lag is operational data — it reveals internal pipeline
     * health and should only be visible to admins.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/lag/{groupId}")
    fun lag(@PathVariable groupId: String): ResponseEntity<Map<String, Any>> {
        val lag = consumerLagService.getLag(groupId)
        return ResponseEntity.ok(mapOf("groupId" to groupId, "lag" to lag))
    }
}
