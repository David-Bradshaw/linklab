package ie.ul.cs4297.linklab.controller

import ie.ul.cs4297.linklab.kafka.LinkClickedEvent
import ie.ul.cs4297.linklab.kafka.LinkClickedProducer
import ie.ul.cs4297.linklab.model.ShortenRequest
import ie.ul.cs4297.linklab.model.ShortenResponse
import ie.ul.cs4297.linklab.model.StatsResponse
import ie.ul.cs4297.linklab.service.ClickEventService
import ie.ul.cs4297.linklab.service.LinkService
import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.access.prepost.PreAuthorize
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.net.URI

/**
 * Weeks 6/7 — provided complete, do not modify.
 */
@RestController
class LinkController(
    private val linkService: LinkService,
    private val clickEventService: ClickEventService,
    private val linkClickedProducer: LinkClickedProducer
) {

    @PostMapping("/api/links")
    fun shorten(@Valid @RequestBody request: ShortenRequest): ResponseEntity<ShortenResponse> {
        val link = linkService.shorten(request.url)
        return ResponseEntity
            .created(URI.create(linkService.buildShortUrl(link.code)))
            .body(ShortenResponse(
                code = link.code,
                shortUrl = linkService.buildShortUrl(link.code),
                originalUrl = link.originalUrl
            ))
    }

    @GetMapping("/{code}")
    fun redirect(
        @PathVariable code: String,
        request: HttpServletRequest
    ): ResponseEntity<Any> {
        val link = linkService.findByCode(code) ?: return ResponseEntity.notFound().build()

        try {
            linkClickedProducer.publish(
                LinkClickedEvent(
                    code = code,
                    referrer = request.getHeader("Referer"),
                    userAgent = request.getHeader("User-Agent")
                )
            )
        } catch (e: Exception) { }

        return ResponseEntity.status(302).header("Location", link.originalUrl).build()
    }

    /**
     * Click analytics are business-sensitive data — only admins should
     * be able to see how many times any link has been clicked.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/links/{code}/stats")
    fun stats(@PathVariable code: String): ResponseEntity<Any> {
        val link = linkService.findByCode(code) ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(StatsResponse(
            code = code,
            originalUrl = link.originalUrl,
            totalClicks = clickEventService.getClickCount(code)
        ))
    }

    /**
     * CPU-bound load test endpoint for Week 8 HPA demonstration.
     * Runs a hash computation to generate real CPU load.
     * Week 8 — provided complete.
     *
     * GET /api/load-test?iterations=100000
     */
    @GetMapping("/api/load-test")
    fun loadTest(@RequestParam(defaultValue = "100000") iterations: Int): ResponseEntity<Any> {
        var hash = 0L
        repeat(iterations.coerceAtMost(1_000_000)) { i ->
            hash = (hash * 31 + i) xor i.toLong().shl(3)
        }
        return ResponseEntity.ok(mapOf("hash" to hash, "iterations" to iterations))
    }
}
