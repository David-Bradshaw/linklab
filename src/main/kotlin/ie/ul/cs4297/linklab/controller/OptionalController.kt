package ie.ul.cs4297.linklab.controller

import ie.ul.cs4297.linklab.service.LeaderboardService
import ie.ul.cs4297.linklab.service.OptimisticCounterService
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * Endpoints for the three optional tasks.
 * These are separate from the main LinkLab API.
 *
 * OPTIONAL TASK 1 — Leaderboard
 *   GET  /api/leaderboard?limit=10
 *
 * OPTIONAL TASK 2 — Concurrency
 *   POST /api/optional/counter/{code}/optimistic  → increment (optimistic lock)
 *   POST /api/optional/counter/{code}/lock        → increment (distributed lock)
 *   POST /api/optional/counter/{code}/reset       → reset to 0 (for testing)
 *   GET  /api/optional/counter/{code}/count       → current count
 *
 * OPTIONAL TASK 3 — DynamoDB Streams
 *   GET  /api/links/{code}/stream-count           → Redis count driven by stream
 */
@RestController
class OptionalController(
    private val leaderboardService: LeaderboardService,
    private val counterService: OptimisticCounterService,
    private val redisTemplate: StringRedisTemplate
) {

    // ── Optional Task 1: Leaderboard ─────────────────────────────────────────

    @GetMapping("/api/leaderboard")
    fun leaderboard(@RequestParam(defaultValue = "10") limit: Int): ResponseEntity<List<Map<String, Any>>> {
        val entries = leaderboardService.getTopLinks(limit).map { (code, clicks) ->
            mapOf("code" to code, "clicks" to clicks)
        }
        return ResponseEntity.ok(entries)
    }

    // ── Optional Task 2: Concurrency ─────────────────────────────────────────

    @PostMapping("/api/optional/counter/{code}/optimistic")
    fun incrementOptimistic(@PathVariable code: String): ResponseEntity<Map<String, Any>> {
        val count = counterService.incrementWithOptimisticLock(code)
            ?: return ResponseEntity.status(503).body(mapOf("error" to "max retries exceeded"))
        return ResponseEntity.ok(mapOf("code" to code, "count" to count, "method" to "optimistic"))
    }

    @PostMapping("/api/optional/counter/{code}/lock")
    fun incrementLock(@PathVariable code: String): ResponseEntity<Map<String, Any>> {
        val count = counterService.incrementWithDistributedLock(code)
            ?: return ResponseEntity.status(503).body(mapOf("error" to "lock acquisition failed"))
        return ResponseEntity.ok(mapOf("code" to code, "count" to count, "method" to "lock"))
    }

    @PostMapping("/api/optional/counter/{code}/reset")
    fun resetCounter(@PathVariable code: String): ResponseEntity<Void> {
        redisTemplate.delete("linklab:counter:$code")
        return ResponseEntity.ok().build()
    }

    @GetMapping("/api/optional/counter/{code}/count")
    fun getCount(@PathVariable code: String): ResponseEntity<Long> {
        return ResponseEntity.ok(counterService.getCount(code))
    }
}
