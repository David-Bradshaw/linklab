package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.repository.LinkRepository
import ie.ul.cs4297.linklab.service.LinkService
import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import ie.ul.cs4297.linklab.search.LinkSearchService
import ie.ul.cs4297.linklab.service.LeaderboardService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doNothing
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.test.context.ActiveProfiles

/**
 * Integration tests for LinkService.
 * Uses the 'test' Spring profile, which swaps MySQL for an in-memory H2 database.
 * This means these tests run without Docker — no docker compose up needed.
 *
 * Week 3 solution is complete in this blueprint.
 * All six tests should PASS immediately — run with: ./gradlew test
 */
@SpringBootTest
@ActiveProfiles("test")
class LinkServiceTest {

    // Mock DynamoDB repository so tests run without DynamoDB Local
    @MockBean
    lateinit var clickEventRepository: ClickEventRepository

    // Mock ES, leaderboard and Redis so tests run without those services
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
        doNothing().`when`(clickEventRepository).createTableIfNotExists()
    }

    @Autowired
    lateinit var linkService: LinkService

    @Autowired
    lateinit var linkRepository: LinkRepository

    @Test
    fun `shorten should persist a link and return it`() {
        val url = "https://www.example.com/some/long/path?query=value"
        val link = linkService.shorten(url)

        assertNotNull(link.id)
        assertEquals(url, link.originalUrl)
        assertEquals(6, link.code.length)
    }

    @Test
    fun `shorten should generate alphanumeric codes only`() {
        val link = linkService.shorten("https://example.com")
        assertTrue(link.code.matches(Regex("[A-Za-z0-9]+")),
            "Code '${link.code}' contains non-alphanumeric characters")
    }

    @Test
    fun `findByCode should return the correct link`() {
        val url = "https://ul.ie"
        val saved = linkService.shorten(url)

        val found = linkService.findByCode(saved.code)
        assertNotNull(found)
        assertEquals(url, found!!.originalUrl)
    }

    @Test
    fun `findByCode should return null for unknown code`() {
        val result = linkService.findByCode("XXXXXX")
        assertNull(result)
    }

    @Test
    fun `buildShortUrl should combine base URL and code correctly`() {
        val shortUrl = linkService.buildShortUrl("abc123")
        assertEquals("http://localhost:8080/abc123", shortUrl)
    }

    @Test
    fun `shorten should generate unique codes for different URLs`() {
        // Shortening 20 different URLs should produce 20 unique codes
        val codes = (1..20).map { i ->
            linkService.shorten("https://example.com/path/$i").code
        }.toSet()

        assertEquals(20, codes.size, "Expected 20 unique codes but got ${codes.size}")
    }
}
