package ie.ul.cs4297.linklab.kafka

import ie.ul.cs4297.linklab.service.ClickEventService
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Service
import java.time.Instant
import ie.ul.cs4297.linklab.service.DailyClickCounts
import ie.ul.cs4297.linklab.service.RecordResult

/**
 * Consumes link-clicked events and writes to the click log and
 * updates the daily click counts.
 */
@Service
class LinkClickedConsumer(private val clickEventService: ClickEventService, private val dailyClickCounts: DailyClickCounts) {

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
            log.error("Click log write threw for code={}", event.code, e)
        }
        try {
            val clickedAt = Instant.parse(event.clickedAt)
            val clickId = "${event.code}:${event.clickedAt}"
            when (dailyClickCounts.record(clickId, event.code, clickedAt)) {
                RecordResult.RECORDED ->
                    log.debug("Daily count updated for code={}", event.code)
                RecordResult.DUPLICATE ->
                    log.info("Duplicate click not counted for code={} at={}", event.code, event.clickedAt)
                RecordResult.FAILED ->
                    log.error("Daily count FAILED for code={} at={}; no automatic retry", event.code, event.clickedAt)
            }
        } catch (e: Exception) {
            // Deliberate policy: report and accept a lost daily count rather than retrying the whole Kafka message and possibly counting twice.
            log.error("Daily count write threw for code={} at={}", event.code, event.clickedAt, e)
        }
    }
}
