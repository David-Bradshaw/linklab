package ie.ul.cs4297.linklab.kafka

import ie.ul.cs4297.linklab.model.Link
import ie.ul.cs4297.linklab.search.LinkSearchService
import ie.ul.cs4297.linklab.service.LeaderboardService
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Service

/**
 * Consumes LinkCreatedEvent from the 'link-created' topic.
 * Week 6 — provided complete, do not modify.
 *
 * Handles the fan-out previously done synchronously in LinkService.shorten():
 *   1. Indexes the link in ElasticSearch
 *   2. Initialises the Redis leaderboard entry
 */
@Service
class LinkCreatedConsumer(
    private val linkSearchService: LinkSearchService,
    private val leaderboardService: LeaderboardService
) {
    private val log = LoggerFactory.getLogger(LinkCreatedConsumer::class.java)

    @KafkaListener(
        topics = [KafkaTopics.LINK_CREATED],
        groupId = "linklab-created-consumer",
        containerFactory = "kafkaListenerContainerFactory"
    )
    fun consume(event: LinkCreatedEvent) {
        log.info("Received link-created: code={}", event.code)
        try {
            linkSearchService.index(Link(code = event.code, originalUrl = event.originalUrl), event.shortUrl)
            leaderboardService.increment(event.code)
        } catch (e: Exception) {
            log.error("Failed to process link-created: code={}, error={}", event.code, e.message)
        }
    }
}
