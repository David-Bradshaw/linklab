package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.kafka.KafkaTopics
import ie.ul.cs4297.linklab.kafka.LinkClickedEvent
import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.kafka.LinkCreatedEvent
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import ie.ul.cs4297.linklab.repository.LinkRepository
import ie.ul.cs4297.linklab.search.LinkSearchService
import ie.ul.cs4297.linklab.service.LeaderboardService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.test.context.ActiveProfiles
import java.util.concurrent.CompletableFuture

/**
 * Tests for Kafka producers.
 * Uses mocked KafkaTemplate — no real Kafka broker needed.
 *
 * WEEK 6 TASK: All tests should PASS once you implement
 * LinkCreatedProducer.publish() and LinkClickedProducer.publish().
 * Run with: ./gradlew test
 */
@SpringBootTest
@ActiveProfiles("test")
class KafkaProducerTest {

    @Autowired lateinit var linkCreatedProducer: LinkCreatedProducer
    @Autowired lateinit var linkClickedProducer: LinkClickedProducer

    @MockBean lateinit var kafkaTemplate: KafkaTemplate<String, Any>
    @MockBean lateinit var clickEventRepository: ClickEventRepository
    @MockBean lateinit var linkSearchService: LinkSearchService
    @MockBean lateinit var leaderboardService: LeaderboardService
    @MockBean lateinit var redisTemplate: StringRedisTemplate
    @MockBean lateinit var linkRepository: LinkRepository

    @BeforeEach
    fun setUp() {
        doNothing().`when`(clickEventRepository).createTableIfNotExists()
        `when`(kafkaTemplate.send(any(), any(), any()))
            .thenReturn(CompletableFuture.completedFuture(null))
    }

    @Test
    fun `LinkCreatedProducer should send to link-created topic with code as key`() {
        val event = LinkCreatedEvent("abc123", "https://ul.ie", "http://localhost:8080/abc123")
        linkCreatedProducer.publish(event)
        verify(kafkaTemplate, times(1)).send(eq(KafkaTopics.LINK_CREATED), eq("abc123"), eq(event))
    }

    @Test
    fun `LinkCreatedProducer should not throw when Kafka is unavailable`() {
        `when`(kafkaTemplate.send(any(), any(), any())).thenThrow(RuntimeException("Kafka unavailable"))
        assertDoesNotThrow {
            linkCreatedProducer.publish(LinkCreatedEvent("abc123", "https://ul.ie", "http://localhost/abc123"))
        }
    }

    @Test
    fun `LinkClickedProducer should send to link-clicked topic with code as key`() {
        val event = LinkClickedEvent(code = "abc123", referrer = "https://google.com")
        linkClickedProducer.publish(event)
        verify(kafkaTemplate, times(1)).send(eq(KafkaTopics.LINK_CLICKED), eq("abc123"), eq(event))
    }

    @Test
    fun `LinkClickedProducer should not throw when Kafka is unavailable`() {
        `when`(kafkaTemplate.send(any(), any(), any())).thenThrow(RuntimeException("Kafka unavailable"))
        assertDoesNotThrow { linkClickedProducer.publish(LinkClickedEvent(code = "abc123")) }
    }
}
