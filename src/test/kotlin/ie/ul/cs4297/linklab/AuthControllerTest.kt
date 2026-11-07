package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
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
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.http.MediaType
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

/**
 * Integration tests for AuthController.
 *
 * WEEK 7 TASK: All tests should PASS once you implement
 * AuthController.register() and AuthController.login().
 * Run with: ./gradlew test
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @MockBean lateinit var clickEventRepository: ClickEventRepository
    @MockBean lateinit var linkSearchService: LinkSearchService
    @MockBean lateinit var leaderboardService: LeaderboardService
    @MockBean lateinit var redisTemplate: StringRedisTemplate
    @MockBean lateinit var kafkaTemplate: KafkaTemplate<String, Any>
    @MockBean lateinit var linkCreatedProducer: LinkCreatedProducer
    @MockBean lateinit var linkClickedProducer: LinkClickedProducer

    @Autowired lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        doNothing().`when`(clickEventRepository).createTableIfNotExists()
    }

    @Test
    fun `register should return 200 with JWT token`() {
        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"testuser123","password":"password123"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.token") { exists() }
            jsonPath("$.username") { value("testuser123") }
            jsonPath("$.role") { value("ROLE_USER") }
        }
    }

    @Test
    fun `register with duplicate username should return 409`() {
        val body = """{"username":"dupuser","password":"password123"}"""
        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON; content = body
        }.andExpect { status { isOk() } }

        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON; content = body
        }.andExpect { status { isConflict() } }
    }

    @Test
    fun `register with short password should return 400`() {
        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"validuser","password":"short"}"""
        }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `login should return 200 with JWT token`() {
        // Register first
        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"loginuser","password":"password123"}"""
        }.andExpect { status { isOk() } }

        // Then login
        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"loginuser","password":"password123"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.token") { exists() }
            jsonPath("$.username") { value("loginuser") }
        }
    }

    @Test
    fun `login with wrong password should return 401`() {
        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"wrongpwuser","password":"password123"}"""
        }.andExpect { status { isOk() } }

        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"wrongpwuser","password":"wrongpassword"}"""
        }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `login with unknown username should return 401`() {
        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"nobody","password":"password123"}"""
        }.andExpect { status { isUnauthorized() } }
    }
}
