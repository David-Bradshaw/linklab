package ie.ul.cs4297.linklab.kafka

import ie.ul.cs4297.linklab.service.ClickEventService
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Service

/**
 * Consumes LinkClickedEvent from the 'link-clicked' topic.
 * Week 6 — provided complete, do not modify.
 *
 * Handles the DynamoDB write previously blocking GET /{code}.
 */
@Service
class LinkClickedConsumer(private val clickEventService: ClickEventService) {

    private val log = LoggerFactory.getLogger(LinkClickedConsumer::class.java)

    @KafkaListener(
        topics = [KafkaTopics.LINK_CLICKED],
        groupId = "linklab-clicked-consumer",
        containerFactory = "kafkaListenerContainerFactory"
    )
    fun consume(event: LinkClickedEvent) {
        log.info("Received link-clicked: code={}", event.code)
        try {
            clickEventService.recordClick(
                code = event.code,
                referrer = event.referrer,
                userAgent = event.userAgent
            )
        } catch (e: Exception) {
            log.error("Failed to process link-clicked: code={}, error={}", event.code, e.message)
        }
    }
}
