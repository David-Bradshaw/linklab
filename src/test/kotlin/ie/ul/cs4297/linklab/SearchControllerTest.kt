package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
import ie.ul.cs4297.linklab.search.LinkDocument
import ie.ul.cs4297.linklab.search.LinkSearchService
import ie.ul.cs4297.linklab.service.LeaderboardService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doNothing
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.Instant

/**
 * Controller-level tests for the ElasticSearch search endpoint, using
 * MockMvc — the full HTTP request/response cycle without a real server.
 * LinkSearchService itself is mocked here; LinkSearchServiceTest already
 * covers its behavior directly.
 *
 * Week 5/6 solution is complete in this blueprint.
 *
 * WEEK 7 TASK: "POST reindex as non-admin should return 403" fails until
 * you add @PreAuthorize("hasRole('ADMIN')") to SearchController.reindex().
 * Everything else here should pass immediately. Run with: ./gradlew test
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "testuser", roles = ["USER"])
class SearchControllerTest {

    @MockBean
    lateinit var clickEventRepository: ClickEventRepository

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

    @Autowired
    lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        doNothing().`when`(clickEventRepository).createTableIfNotExists()
    }

    @Test
    fun `GET search with blank query should return 400`() {
        mockMvc.get("/api/links/search?q=").andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `GET search should return matching results`() {
        val doc = LinkDocument("abc123", "https://ul.ie/courses", "http://localhost:8080/abc123", Instant.now().toString())
        `when`(linkSearchService.search("university")).thenReturn(listOf(doc))

        mockMvc.get("/api/links/search?q=university").andExpect {
            status { isOk() }
            jsonPath("$[0].code") { value("abc123") }
        }
    }

    @Test
    fun `GET search should return empty array when no results`() {
        `when`(linkSearchService.search("nomatch")).thenReturn(emptyList())

        mockMvc.get("/api/links/search?q=nomatch").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(0) }
        }
    }

    @Test
    @WithMockUser(username = "admin", roles = ["ADMIN"])
    fun `POST reindex as admin should return the reindexed count`() {
        `when`(linkSearchService.reindexAll()).thenReturn(3)

        mockMvc.post("/api/links/reindex").andExpect {
            status { isOk() }
            jsonPath("$.reindexed") { value(3) }
        }
    }

    @Test
    fun `POST reindex as non-admin should return 403`() {
        // Class-level @WithMockUser(roles = ["USER"]) applies here.
        // WEEK 7 TASK: fails until @PreAuthorize("hasRole('ADMIN')") is
        // added to SearchController.reindex(). Expected.
        mockMvc.post("/api/links/reindex").andExpect {
            status { isForbidden() }
        }
    }
}
