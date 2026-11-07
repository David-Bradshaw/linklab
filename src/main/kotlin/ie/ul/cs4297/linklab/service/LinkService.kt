package ie.ul.cs4297.linklab.service

import ie.ul.cs4297.linklab.kafka.LinkCreatedEvent
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.model.Link
import ie.ul.cs4297.linklab.repository.LinkRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

/**
 * Week 6 — provided complete, do not modify.
 *
 * shorten() publishes a Kafka event instead of calling ES/leaderboard
 * directly — LinkCreatedConsumer handles that fan-out asynchronously.
 */
@Service
class LinkService(
    private val linkRepository: LinkRepository,
    private val redisTemplate: StringRedisTemplate,
    private val linkCreatedProducer: LinkCreatedProducer,
    @Value("\${linklab.base-url}") private val baseUrl: String,
    @Value("\${linklab.cache.ttl-hours:24}") private val cacheTtlHours: Long
) {
    private val log = LoggerFactory.getLogger(LinkService::class.java)

    fun shorten(originalUrl: String): Link {
        var code = generateCode()
        while (linkRepository.findByCode(code).isPresent) code = generateCode()
        val link = linkRepository.save(Link(code = code, originalUrl = originalUrl))

        try {
            linkCreatedProducer.publish(
                LinkCreatedEvent(
                    code = link.code,
                    originalUrl = link.originalUrl,
                    shortUrl = buildShortUrl(link.code)
                )
            )
        } catch (e: Exception) {
            log.warn("Failed to publish link-created event: {}", e.message)
        }

        return link
    }

    fun findByCode(code: String): Link? {
        val key = "link:$code"
        try {
            val cached = redisTemplate.opsForValue().get(key)
            if (cached != null) return Link(code = code, originalUrl = cached)
        } catch (e: Exception) {
            log.warn("Redis unavailable, falling back to MySQL: {}", e.message)
        }
        val link = linkRepository.findByCode(code).orElse(null) ?: return null
        try {
            redisTemplate.opsForValue().set(key, link.originalUrl, Duration.ofHours(cacheTtlHours))
        } catch (e: Exception) {
            log.warn("Failed to cache link: {}", e.message)
        }
        return link
    }

    fun buildShortUrl(code: String): String = "$baseUrl/$code"

    private val alphabet = ('A'..'Z') + ('a'..'z') + ('0'..'9')
    private fun generateCode(): String = (1..6).map { alphabet.random() }.joinToString("")
}
