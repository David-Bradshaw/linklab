package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.controller.LinkController
import ie.ul.cs4297.linklab.counts.DailyClickCounts
import ie.ul.cs4297.linklab.counts.DayCount
import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.model.Link
import ie.ul.cs4297.linklab.security.JwtAuthFilter
import ie.ul.cs4297.linklab.security.JwtUtil
import ie.ul.cs4297.linklab.security.OAuth2SuccessHandler
import ie.ul.cs4297.linklab.security.SecurityConfig
import ie.ul.cs4297.linklab.service.LinkService
import java.time.LocalDate
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Import
import org.springframework.security.test.context.support.WithAnonymousUser
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@WebMvcTest(LinkController::class)
@Import(SecurityConfig::class, JwtAuthFilter::class, JwtUtil::class)
@ActiveProfiles("test")
@WithMockUser(roles = ["ADMIN"])
class ReaderStatsTest {
    @Autowired lateinit var mvc: MockMvc
    @MockBean lateinit var counts: DailyClickCounts
    @MockBean lateinit var links: LinkService
    @MockBean lateinit var producer: LinkClickedProducer
    // Keep the real security chain, JWT filter and method authorization.
    @Autowired lateinit var jwtUtil: JwtUtil
    @MockBean lateinit var oauthHandler: OAuth2SuccessHandler

    private fun knownLink() {
        `when`(links.findByCode("abc123")).thenReturn(Link(code = "abc123", originalUrl = "https://example.com"))
    }

    @Test fun `omitting days requests seven entries from the store`() {
        knownLink()
        val day = LocalDate.of(2026, 11, 7)
        val rows = (6 downTo 0).map { DayCount(day.minusDays(it.toLong()), if (it == 0) 7L else 0L) }
        `when`(counts.countsFor("abc123", 7)).thenReturn(rows)
        mvc.get("/api/links/abc123/stats").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(7) }
            jsonPath("$[0].day") { value("2026-11-01") }
            jsonPath("$[0].clicks") { value(0) }
            jsonPath("$[6].day") { value("2026-11-07") }
            jsonPath("$[6].clicks") { value(7) }
        }
        verify(counts).countsFor("abc123", 7)
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 3, 90])
    fun `valid window is forwarded unchanged`(days: Int) {
        knownLink()
        `when`(counts.countsFor("abc123", days)).thenReturn(emptyList())
        mvc.get("/api/links/abc123/stats") { param("days", days.toString()) }.andExpect { status { isOk() } }
        verify(counts).countsFor("abc123", days)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1", "91", "10000", "abc", "1.5", "2147483648", "", " "])
    fun `invalid windows return 400 without reading either store`(days: String) {
        mvc.get("/api/links/abc123/stats") { param("days", days) }.andExpect {
            status { isBadRequest() }
            jsonPath("$.error") { value("VALIDATION_ERROR") }
        }
        verifyNoInteractions(counts, links)
    }

    @Test fun `unknown link is 404 rather than a zero filled success`() {
        mvc.get("/api/links/missing/stats?days=3").andExpect { status { isNotFound() } }
        verifyNoInteractions(counts)
    }

    @Test fun `existing link with no clicks returns the store zeros`() {
        knownLink()
        `when`(counts.countsFor("abc123", 1)).thenReturn(listOf(DayCount(LocalDate.of(2026, 11, 7), 0L)))
        mvc.get("/api/links/abc123/stats?days=1").andExpect {
            status { isOk() }
            jsonPath("$[0].clicks") { value(0) }
        }
    }

    @Test @WithMockUser(roles = ["USER"])
    fun `ordinary users cannot read daily analytics`() {
        mvc.get("/api/links/abc123/stats?days=3").andExpect { status { isForbidden() } }
        verifyNoInteractions(counts, links)
    }

    @Test @WithAnonymousUser
    fun `anonymous requests require authentication`() {
        mvc.get("/api/links/abc123/stats?days=3").andExpect { status { isUnauthorized() } }
        verifyNoInteractions(counts, links)
    }

    @Test fun `pending real store remains an honest 501`() {
        knownLink()
        `when`(counts.countsFor("abc123", 3)).thenAnswer { throw NotImplementedError("Store pending") }
        mvc.get("/api/links/abc123/stats?days=3").andExpect { status { isNotImplemented() } }
    }

    @Test @WithAnonymousUser
    fun `a real admin bearer token can read the daily endpoint`() {
        knownLink()
        `when`(counts.countsFor("abc123", 1)).thenReturn(listOf(DayCount(LocalDate.of(2026, 11, 7), 2L)))
        mvc.get("/api/links/abc123/stats?days=1") {
            header("Authorization", "Bearer ${jwtUtil.generate("demo-admin", "ROLE_ADMIN")}")
        }.andExpect {
            status { isOk() }
            jsonPath("$[0].clicks") { value(2) }
        }
    }

    @Test fun `store failures are not disguised as zero counts`() {
        knownLink()
        `when`(counts.countsFor("abc123", 3)).thenThrow(IllegalStateException("store unavailable"))
        mvc.get("/api/links/abc123/stats?days=3").andExpect {
            status { isInternalServerError() }
            jsonPath("$.error") { value("INTERNAL_ERROR") }
        }
    }
}
