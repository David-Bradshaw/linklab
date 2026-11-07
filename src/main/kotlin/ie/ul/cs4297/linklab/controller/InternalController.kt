package ie.ul.cs4297.linklab.controller

import ie.ul.cs4297.linklab.model.ClickEventSql
import ie.ul.cs4297.linklab.repository.ClickEventSqlRepository
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import kotlin.system.measureTimeMillis

@RestController
@RequestMapping("/api/internal")
class InternalController(
    private val clickEventSqlRepository: ClickEventSqlRepository,
    private val redisTemplate: StringRedisTemplate
) {
    @PostMapping("/clicks/{code}")
    fun recordSqlClick(@PathVariable code: String): ResponseEntity<Void> {
        clickEventSqlRepository.save(ClickEventSql(code = code))
        return ResponseEntity.ok().build()
    }

    @GetMapping("/clicks/{code}/count")
    fun countSqlClicks(@PathVariable code: String): ResponseEntity<Map<String, Any>> {
        var count = 0L
        val latency = measureTimeMillis { count = clickEventSqlRepository.countByCode(code) }
        return ResponseEntity.ok(mapOf("count" to count, "latencyMs" to latency))
    }

    @GetMapping("/clicks/count-all")
    fun countAllSqlClicks(): ResponseEntity<Map<String, Any>> {
        var count = 0L
        val latency = measureTimeMillis { count = clickEventSqlRepository.countAll() }
        return ResponseEntity.ok(mapOf("count" to count, "latencyMs" to latency))
    }

    @PostMapping("/counter/{code}/reset")
    fun resetCounter(@PathVariable code: String): ResponseEntity<Void> {
        redisTemplate.delete("linklab:counter:$code")
        return ResponseEntity.ok().build()
    }
}
