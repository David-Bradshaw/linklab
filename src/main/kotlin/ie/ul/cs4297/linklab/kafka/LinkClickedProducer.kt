package ie.ul.cs4297.linklab.kafka

import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service

/**
 * Publishes LinkClickedEvent to the 'link-clicked' Kafka topic.
 * Week 6 — provided complete, do not modify.
 *
 * Called from LinkController.redirect() after a successful redirect.
 * Replaces the synchronous clickEventService.recordClick() call —
 * now done by LinkClickedConsumer.
 *
 * THINK ABOUT:
 *   - Before Kafka: redirect blocked while DynamoDB was written.
 *     After Kafka: redirect returns immediately. Measure the difference.
 *   - If Kafka is down, clicks are lost (fire-and-forget).
 *     Optional Task 2 (dead letter queue) addresses this.
 */
@Service
class LinkClickedProducer(private val kafkaTemplate: KafkaTemplate<String, Any>) {

    private val log = LoggerFactory.getLogger(LinkClickedProducer::class.java)

    fun publish(event: LinkClickedEvent) {
        try {
            kafkaTemplate.send(KafkaTopics.LINK_CLICKED, event.code, event)
        } catch (e: Exception) {
            log.warn("Failed to publish link-clicked event: {}", e.message)
        }
    }
}
