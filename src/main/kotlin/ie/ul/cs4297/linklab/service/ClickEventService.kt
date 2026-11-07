package ie.ul.cs4297.linklab.service

import ie.ul.cs4297.linklab.model.ClickEvent
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class ClickEventService(private val clickEventRepository: ClickEventRepository) {

    private val log = LoggerFactory.getLogger(ClickEventService::class.java)

    @PostConstruct
    fun init() {
        try {
            clickEventRepository.createTableIfNotExists()
        } catch (e: Exception) {
            log.error("Failed to initialise DynamoDB table: {}", e.message)
        }
    }

    fun recordClick(code: String, referrer: String? = null, userAgent: String? = null) {
        try {
            val event = ClickEvent().apply {
                this.code = code
                this.clickedAt = "${Instant.now()}-${(1000..9999).random()}"
                this.referrer = referrer
                this.userAgent = userAgent
            }
            clickEventRepository.record(event)
        } catch (e: Exception) {
            log.warn("Failed to record click: {}", e.message)
        }
    }

    fun getClickCount(code: String): Long {
        return try {
            clickEventRepository.countByCode(code)
        } catch (e: Exception) {
            log.warn("Failed to get click count: {}", e.message)
            0L
        }
    }
}
