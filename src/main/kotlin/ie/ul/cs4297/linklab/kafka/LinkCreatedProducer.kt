package ie.ul.cs4297.linklab.kafka

import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service

/**
 * Publishes LinkCreatedEvent to the 'link-created' Kafka topic.
 * Week 6 — provided complete, do not modify.
 *
 * Called from LinkService.shorten() after saving to MySQL.
 * Replaces the synchronous calls to linkSearchService.index()
 * and leaderboardService.increment() — now done by LinkCreatedConsumer.
 *
 * THINK ABOUT:
 *   - If Kafka is down, should shorten() fail? (No — MySQL save succeeded)
 *   - kafkaTemplate.send() returns CompletableFuture. Block on it or fire-and-forget?
 *   - What if the consumer is down when you publish? (Kafka retains the message)
 */
@Service
class LinkCreatedProducer(private val kafkaTemplate: KafkaTemplate<String, Any>) {

    private val log = LoggerFactory.getLogger(LinkCreatedProducer::class.java)

    fun publish(event: LinkCreatedEvent) {
        try {
            kafkaTemplate.send(KafkaTopics.LINK_CREATED, event.code, event)
        } catch (e: Exception) {
            log.warn("Failed to publish link-created event: {}", e.message)
        }
    }
}
