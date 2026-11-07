package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.model.Link
import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import ie.ul.cs4297.linklab.repository.LinkRepository
import ie.ul.cs4297.linklab.service.LeaderboardService
import ie.ul.cs4297.linklab.search.LinkDocument
import ie.ul.cs4297.linklab.search.LinkSearchRepository
import ie.ul.cs4297.linklab.search.LinkSearchService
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
import java.time.Instant

/**
 * Tests for LinkSearchService.
 * ElasticSearch repository is mocked — no ES running needed.
 *
 * WEEK 5 TASK: All tests should PASS once you implement
 * LinkSearchService.index() and LinkSearchService.search().
 * Run with: ./gradlew test
 */
@SpringBootTest
@ActiveProfiles("test")
class LinkSearchServiceTest {

    // Mockito's any() returns null, which crashes Kotlin's null-check on
    // findByOriginalUrlContaining's non-nullable String parameter.
    private fun <T> anyNonNull(): T {
        any<T>()
        return null as T
    }

    @Autowired
    lateinit var linkSearchService: LinkSearchService

    @MockBean
    lateinit var linkSearchRepository: LinkSearchRepository

    // Prevent ClickEventService.init() from connecting to DynamoDB
    @MockBean
    lateinit var clickEventRepository: ClickEventRepository

    // Prevent LinkService from needing real Redis, LeaderboardService, LinkRepository
    @MockBean
    lateinit var stringRedisTemplate: StringRedisTemplate

    @MockBean
    lateinit var leaderboardService: LeaderboardService

    @MockBean
    lateinit var linkRepository: LinkRepository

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
    }

    @Test
    fun `index should save document to ElasticSearch`() {
        val link = Link(code = "abc123", originalUrl = "https://ul.ie")
        `when`(linkSearchRepository.save(any())).thenReturn(
            LinkDocument("abc123", "https://ul.ie", "http://localhost:8080/abc123", Instant.now().toString())
        )

        linkSearchService.index(link, "http://localhost:8080/abc123")

        verify(linkSearchRepository, times(1)).save(
            argThat { doc -> doc.code == "abc123" && doc.originalUrl == "https://ul.ie" }
        )
    }

    @Test
    fun `index should not throw when ElasticSearch is unavailable`() {
        `when`(linkSearchRepository.save(any())).thenThrow(RuntimeException("ES unavailable"))
        val link = Link(code = "abc123", originalUrl = "https://ul.ie")

        assertDoesNotThrow { linkSearchService.index(link, "http://localhost:8080/abc123") }
    }

    @Test
    fun `search should return results from ElasticSearch`() {
        val doc = LinkDocument("abc123", "https://ul.ie/courses", "http://localhost:8080/abc123", Instant.now().toString())
        `when`(linkSearchRepository.findByOriginalUrlContaining("university")).thenReturn(listOf(doc))

        val results = linkSearchService.search("university")

        assertEquals(1, results.size)
        assertEquals("abc123", results[0].code)
    }

    @Test
    fun `search should return empty list when no results`() {
        `when`(linkSearchRepository.findByOriginalUrlContaining(anyNonNull())).thenReturn(emptyList())

        val results = linkSearchService.search("nomatch")

        assertEquals(0, results.size)
    }

    @Test
    fun `search should return empty list when ElasticSearch is unavailable`() {
        `when`(linkSearchRepository.findByOriginalUrlContaining(anyNonNull()))
            .thenThrow(RuntimeException("ES unavailable"))

        val results = linkSearchService.search("anything")

        assertEquals(0, results.size)
    }
}
