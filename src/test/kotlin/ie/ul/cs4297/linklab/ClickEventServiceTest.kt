package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import ie.ul.cs4297.linklab.search.LinkSearchService
import ie.ul.cs4297.linklab.service.ClickEventService
import ie.ul.cs4297.linklab.service.LeaderboardService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.test.context.ActiveProfiles

/**
 * Tests for ClickEventService.
 *
 * DynamoDB is mocked so these tests run without Docker.
 *
 * Week 4 solution is complete in this blueprint.
 * All five tests should PASS immediately — run with: ./gradlew test
 */
@SpringBootTest
@ActiveProfiles("test")
class ClickEventServiceTest {

    // Mockito's any()/argThat() return null, which crashes Kotlin's null-check
    // on non-nullable parameters (ClickEvent, String). These wrap them safely.
    private fun <T> anyNonNull(): T {
        any<T>()
        return null as T
    }

    private fun <T> argThatNonNull(matcher: (T) -> Boolean): T {
        argThat<T> { matcher(it) }
        return null as T
    }

    @Autowired
    lateinit var clickEventService: ClickEventService

    @MockBean
    lateinit var clickEventRepository: ClickEventRepository

    // Needed by LinkService which is part of the Spring context
    @MockBean
    lateinit var linkSearchService: LinkSearchService

    @MockBean
    lateinit var leaderboardService: LeaderboardService

    @MockBean
    lateinit var redisTemplate: StringRedisTemplate

    // Mock Kafka producers — needed by LinkService and LinkController
    @MockBean
    lateinit var kafkaTemplate: KafkaTemplate<String, Any>

    @MockBean
    lateinit var linkCreatedProducer: LinkCreatedProducer

    @MockBean
    lateinit var linkClickedProducer: LinkClickedProducer

    @BeforeEach
    fun setUp() {
        // Prevent real DynamoDB table creation in tests
        doNothing().`when`(clickEventRepository).createTableIfNotExists()
    }

    @Test
    fun `recordClick should call repository with correct code`() {
        doNothing().`when`(clickEventRepository).record(anyNonNull())

        clickEventService.recordClick("abc123")

        verify(clickEventRepository, times(1)).record(
            argThatNonNull { event -> runCatching { event.code == "abc123" }.getOrDefault(false) }
        )
    }

    @Test
    fun `recordClick should set clickedAt timestamp`() {
        doNothing().`when`(clickEventRepository).record(anyNonNull())

        clickEventService.recordClick("abc123")

        verify(clickEventRepository).record(
            argThatNonNull { event -> runCatching { event.clickedAt.isNotBlank() }.getOrDefault(false) }
        )
    }

    @Test
    fun `getClickCount should return count from repository`() {
        `when`(clickEventRepository.countByCode("abc123")).thenReturn(42L)

        val count = clickEventService.getClickCount("abc123")

        assertEquals(42L, count)
    }

    @Test
    fun `getClickCount should return 0 when repository throws`() {
        `when`(clickEventRepository.countByCode(anyNonNull()))
            .thenThrow(RuntimeException("DynamoDB unavailable"))

        val count = clickEventService.getClickCount("abc123")

        assertEquals(0L, count)
    }

    @Test
    fun `recordClick should not throw when repository fails`() {
        doThrow(RuntimeException("DynamoDB unavailable"))
            .`when`(clickEventRepository).record(anyNonNull())

        assertDoesNotThrow {
            clickEventService.recordClick("abc123")
        }
    }
}
