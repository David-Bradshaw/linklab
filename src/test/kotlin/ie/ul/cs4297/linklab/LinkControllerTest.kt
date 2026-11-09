package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.counts.DailyClickCounts
import ie.ul.cs4297.linklab.counts.DayCount
import org.mockito.Mockito.`when`
import java.time.LocalDate
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import ie.ul.cs4297.linklab.search.LinkSearchService
import ie.ul.cs4297.linklab.service.LeaderboardService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doNothing
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithAnonymousUser
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

/**
 * Controller-level integration tests using MockMvc.
 * These test the full HTTP request/response cycle without starting a real server.
 *
 * Weeks 3/6/7 solution is complete in this blueprint. Run with: ./gradlew test
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "testuser", roles = ["USER"])
class LinkControllerTest {

    @MockBean
    lateinit var dailyClickCounts: DailyClickCounts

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
    lateinit var mockMvc: MockMvc

    @Test
    fun `POST api-links should return 201 with shortUrl`() {
        mockMvc.post("/api/links") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"url": "https://www.example.com"}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.code") { exists() }
            jsonPath("$.shortUrl") { value(org.hamcrest.Matchers.startsWith("http://localhost:8080/")) }
            jsonPath("$.originalUrl") { value("https://www.example.com") }
        }
    }

    @Test
    fun `POST api-links with invalid URL should return 400`() {
        mockMvc.post("/api/links") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"url": "not-a-url"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.error") { exists() }
        }
    }

    @Test
    fun `POST api-links with missing url field should return 400`() {
        mockMvc.post("/api/links") {
            contentType = MediaType.APPLICATION_JSON
            content = """{}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `GET code should redirect to original URL`() {
        // First, create a short link
        val result = mockMvc.post("/api/links") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"url": "https://www.ul.ie"}"""
        }.andReturn()

        val body = result.response.contentAsString
        val code = Regex(""""code"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1)
            ?: error("Could not extract code from response: $body")

        // Then, follow the short link
        mockMvc.get("/$code").andExpect {
            status { isFound() } // 302
            header { string("Location", "https://www.ul.ie") }
        }
    }

    @Test
    fun `GET unknown code should return 404`() {
        mockMvc.get("/XXXXXX").andExpect {
            status { isNotFound() }
        }
    }

    @Test
    @WithMockUser(username = "admin", roles = ["ADMIN"])
    fun `GET stats as admin should return click count`() {
        val result = mockMvc.post("/api/links") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"url": "https://www.ul.ie"}"""
        }.andReturn()

        val body = result.response.contentAsString
        val code = Regex(""""code"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1)
            ?: error("Could not extract code from response: $body")

        `when`(dailyClickCounts.countsFor(code, 7)).thenReturn(listOf(DayCount(LocalDate.of(2026, 11, 7), 4L)))
        mockMvc.get("/api/links/$code/stats").andExpect {
            status { isOk() }
            jsonPath("$[0].day") { value("2026-11-07") }
            jsonPath("$[0].clicks") { value(4) }
        }
    }

    @Test
    fun `GET stats as non-admin should return 403`() {
        // Class-level @WithMockUser(roles = ["USER"]) applies here.
        val result = mockMvc.post("/api/links") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"url": "https://www.ul.ie"}"""
        }.andReturn()

        val body = result.response.contentAsString
        val code = Regex(""""code"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1)
            ?: error("Could not extract code from response: $body")

        mockMvc.get("/api/links/$code/stats").andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithAnonymousUser
    fun `POST api-links with no token should return 401 not a redirect`() {
        // Regression guard: SecurityConfig's oauth2Login() has its own default
        // authentication entry point (a 302 to GitHub's real login page) that
        // wins if no explicit entry point is configured — wrong for a
        // stateless JSON API. See the exceptionHandling comment in
        // SecurityConfig for the full explanation.
        mockMvc.post("/api/links") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"url": "https://www.ul.ie"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.error") { value("UNAUTHORIZED") }
        }
    }
}
