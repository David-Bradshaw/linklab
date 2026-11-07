package ie.ul.cs4297.linklab.controller

import ie.ul.cs4297.linklab.search.LinkSearchService
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/links")
class SearchController(private val linkSearchService: LinkSearchService) {

    @GetMapping("/search")
    fun search(@RequestParam q: String): ResponseEntity<Any> {
        if (q.isBlank()) return ResponseEntity.badRequest()
            .body(mapOf("error" to "VALIDATION_ERROR", "message" to "Query must not be blank", "status" to 400))
        return try {
            ResponseEntity.ok(linkSearchService.search(q))
        } catch (e: Exception) {
            ResponseEntity.status(503)
                .body(mapOf("error" to "SERVICE_UNAVAILABLE", "message" to "Search unavailable", "status" to 503))
        }
    }

    /**
     * Only admins should be able to trigger a full ES reindex —
     * it reads every link from MySQL and writes to ES (expensive).
     * A user token receives 403 Forbidden.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/reindex")
    fun reindex(): ResponseEntity<Any> {
        return try {
            val count = linkSearchService.reindexAll()
            ResponseEntity.ok(mapOf("reindexed" to count))
        } catch (e: Exception) {
            ResponseEntity.status(503)
                .body(mapOf("error" to "SERVICE_UNAVAILABLE", "message" to "Reindex failed", "status" to 503))
        }
    }
}
