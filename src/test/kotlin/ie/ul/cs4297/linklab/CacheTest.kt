package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import ie.ul.cs4297.linklab.search.LinkSearchService
import ie.ul.cs4297.linklab.service.LeaderboardService
import ie.ul.cs4297.linklab.service.LinkService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.ValueOperations
import org.springframework.test.context.ActiveProfiles
import java.time.Duration

/**
 * Tests for the Redis cache-aside implementation in LinkService.
 * These tests mock Redis so they run without a real Redis container.
 *
 * Week 3 solution is complete in this blueprint.
 * All three tests should PASS immediately — run with: ./gradlew test
 */
@SpringBootTest
@ActiveProfiles("test")
class CacheTest {

    @Autowired
    lateinit var linkService: LinkService

    // Mock DynamoDB repository so tests run without DynamoDB Local
    @MockBean
    lateinit var clickEventRepository: ClickEventRepository

    // Mock ES and leaderboard so tests run without ElasticSearch or Redis
    @MockBean
    lateinit var linkSearchService: LinkSearchService

    @MockBean
    lateinit var leaderboardService: LeaderboardService

    @MockBean
    lateinit var redisTemplate: StringRedisTemplate

    private val valueOps = mock(ValueOperations::class.java) as ValueOperations<String, String>

    // Mock Kafka producers — needed by LinkService and LinkController
    @MockBean
    lateinit var kafkaTemplate: KafkaTemplate<String, Any>

    @MockBean
    lateinit var linkCreatedProducer: LinkCreatedProducer

    @MockBean
    lateinit var linkClickedProducer: LinkClickedProducer

    @BeforeEach
    fun setUp() {
        doNothing().`when`(clickEventRepository).createTableIfNotExists()
        `when`(redisTemplate.opsForValue()).thenReturn(valueOps)
    }

    @Test
    fun `cache miss should query MySQL and store result in Redis`() {
        // Given: Redis has no entry for this code
        val url = "https://www.ul.ie"
        val link = linkService.shorten(url)
        `when`(valueOps.get("link:${link.code}")).thenReturn(null)

        // When: we look up the code
        val result = linkService.findByCode(link.code)

        // Then: result is correct
        assertNotNull(result)
        assertEquals(url, result!!.originalUrl)

        // And: the result was stored in Redis
        verify(valueOps, atLeastOnce()).set(
            eq("link:${link.code}"),
            eq(url),
            any<Duration>()
        )
    }

    @Test
    fun `cache hit should return cached value without querying MySQL`() {
        // Given: Redis has a cached entry
        val code = "cached"
        val cachedUrl = "https://cached.example.com"
        `when`(valueOps.get("link:$code")).thenReturn(cachedUrl)

        // When: we look up the code
        val result = linkService.findByCode(code)

        // Then: result comes from cache
        assertNotNull(result)
        assertEquals(cachedUrl, result!!.originalUrl)
    }

    @Test
    fun `unknown code should return null and not cache anything`() {
        `when`(valueOps.get(any())).thenReturn(null)

        val result = linkService.findByCode("XXXXXX")

        assertNull(result)
        verify(valueOps, never()).set(any<String>(), any<String>(), any<Duration>())
    }
}
