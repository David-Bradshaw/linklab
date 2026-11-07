package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.kafka.ConsumerLagService
import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.kafka.LinkCreatedProducer
import ie.ul.cs4297.linklab.repository.ClickEventRepository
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

/**
 * Controller-level tests for the Kafka consumer lag endpoint.
 * ConsumerLagService itself is mocked here — its real implementation is
 * Week 6's Optional Task 1, independently unimplemented (TODO), which
 * doesn't affect these RBAC checks.
 *
 * WEEK 7 TASK: "GET lag as non-admin should return 403" fails until you
 * add @PreAuthorize("hasRole('ADMIN')") to KafkaOptionalController.lag().
 * The admin case passes immediately. Run with: ./gradlew test
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "testuser", roles = ["USER"])
class KafkaOptionalControllerTest {

    @MockBean
    lateinit var clickEventRepository: ClickEventRepository

    @MockBean
    lateinit var linkSearchService: LinkSearchService

    @MockBean
    lateinit var leaderboardService: LeaderboardService

    @MockBean
    lateinit var redisTemplate: StringRedisTemplate

    @MockBean
    lateinit var kafkaTemplate: KafkaTemplate<String, Any>

    @MockBean
    lateinit var linkCreatedProducer: LinkCreatedProducer

    @MockBean
    lateinit var linkClickedProducer: LinkClickedProducer

    @MockBean
    lateinit var consumerLagService: ConsumerLagService

    @Autowired
    lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        doNothing().`when`(clickEventRepository).createTableIfNotExists()
    }

    @Test
    @WithMockUser(username = "admin", roles = ["ADMIN"])
    fun `GET lag as admin should return the lag count`() {
        `when`(consumerLagService.getLag("linklab-created-consumer")).thenReturn(42L)

        mockMvc.get("/api/optional/kafka/lag/linklab-created-consumer").andExpect {
            status { isOk() }
            jsonPath("$.groupId") { value("linklab-created-consumer") }
            jsonPath("$.lag") { value(42) }
        }
    }

    @Test
    fun `GET lag as non-admin should return 403`() {
        // Class-level @WithMockUser(roles = ["USER"]) applies here.
        mockMvc.get("/api/optional/kafka/lag/linklab-created-consumer").andExpect {
            status { isForbidden() }
        }
    }
}
