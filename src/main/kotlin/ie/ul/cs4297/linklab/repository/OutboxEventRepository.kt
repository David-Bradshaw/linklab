package ie.ul.cs4297.linklab.repository

import ie.ul.cs4297.linklab.model.OutboxEvent
import org.springframework.data.jpa.repository.JpaRepository

/**
 * OPTIONAL TASK 3 — Outbox pattern. See OutboxEvent and OutboxPoller.
 */
interface OutboxEventRepository : JpaRepository<OutboxEvent, Long> {

    // TODO: Add findByPublishedAtIsNull(): List<OutboxEvent>
    // Spring Data generates this automatically from the method name, same
    // as findByCode() on LinkRepository.
}
