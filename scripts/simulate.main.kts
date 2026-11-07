#!/usr/bin/env kotlin

/**
 * LinkLab Load Balancer Simulation
 * CS4297 Applied System Design — Week 3 & 4
 *
 * Sends concurrent HTTP requests to the NGINX load balancer and reports
 * how traffic is distributed across the two link-service instances.
 *
 * Usage:
 *   # First, shorten a URL and note the code:
 *   curl -s -X POST http://localhost/api/links \
 *        -H "Content-Type: application/json" \
 *        -d '{"url":"https://www.ul.ie"}' | grep code
 *
 *   # Then run this script with that code:
 *   kotlinc -script scripts/simulate.main.kts -- --code abc123
 *   kotlinc -script scripts/simulate.main.kts -- --code abc123 --requests 500 --concurrency 20
 *   kotlinc -script scripts/simulate.main.kts -- --code abc123 --mode least_conn
 *
 * Requirements:
 *   - NGINX running on http://localhost (port 80)
 *   - Both link-service-1 and link-service-2 running
 *   - A valid short code (create one with POST /api/links first)
 *
 * Read through this script before running it.
 * Understand what each section does before you look at the results.
 * Check-in B will ask you to explain what you observed.
 */

@file:DependsOn("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")

import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.measureTime

// ── Parse arguments ───────────────────────────────────────────────────────────

val argMap = args.toList()
    .chunked(2)
    .filter { it.size == 2 && it[0].startsWith("--") }
    .associate { (k, v) -> k.removePrefix("--") to v }

val shortCode   = argMap["code"]       ?: error("Usage: kotlinc -script scripts/simulate.main.kts -- --code <code>")
val totalReqs   = argMap["requests"]?.toInt()     ?: 200
val concurrency = argMap["concurrency"]?.toInt()  ?: 10
val baseUrl     = argMap["url"]        ?: "http://localhost"
val mode        = argMap["mode"]       ?: "round-robin"

val targetUrl = "$baseUrl/$shortCode"

// ── State ─────────────────────────────────────────────────────────────────────

data class Result(
    val statusCode: Int,
    val latencyMs: Long,
    val serverInstance: String,   // parsed from X-Served-By header if present
    val error: String? = null
)

val results   = mutableListOf<Result>()
val resultsMu = java.util.concurrent.locks.ReentrantLock()
val completed = AtomicInteger(0)
val errors    = AtomicInteger(0)

// ── Banner ────────────────────────────────────────────────────────────────────

println("""
╔══════════════════════════════════════════════════════╗
║        LinkLab Load Balancer Simulation              ║
║        CS4297 Applied System Design — Week 3 & 4         ║
╚══════════════════════════════════════════════════════╝

  Target URL   : $targetUrl
  Total requests: $totalReqs
  Concurrency  : $concurrency threads
  Mode         : $mode
  
  Sending requests...
""".trimIndent())

// ── Send one request ──────────────────────────────────────────────────────────

fun sendRequest(url: String): Result {
    val start = System.nanoTime()
    return try {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.apply {
            requestMethod = "GET"
            instanceFollowRedirects = false   // we want the 302, not the final page
            connectTimeout = 5_000
            readTimeout    = 5_000
        }
        val status   = conn.responseCode
        val latency  = (System.nanoTime() - start).nanoseconds.inWholeMilliseconds

        // NGINX can be configured to add an X-Served-By header identifying the upstream.
        // We add this in nginx.conf via: add_header X-Served-By $upstream_addr;
        val server = conn.getHeaderField("X-Served-By") ?: "unknown"
        conn.disconnect()
        Result(status, latency, server)
    } catch (e: Exception) {
        val latency = (System.nanoTime() - start).nanoseconds.inWholeMilliseconds
        errors.incrementAndGet()
        Result(-1, latency, "error", e.message)
    }
}

// ── Run simulation ────────────────────────────────────────────────────────────

val totalTime = measureTime {
    runBlocking {
        val dispatcher = Dispatchers.IO.limitedParallelism(concurrency)
        val jobs = (1..totalReqs).map {
            async(dispatcher) {
                val result = sendRequest(targetUrl)
                completed.incrementAndGet()

                // Progress indicator every 50 requests
                if (completed.get() % 50 == 0) {
                    print("  ${completed.get()}/$totalReqs requests sent...\r")
                }

                resultsMu.lock()
                try { results.add(result) } finally { resultsMu.unlock() }
            }
        }
        jobs.awaitAll()
    }
}

// ── Analyse results ───────────────────────────────────────────────────────────

val successful   = results.filter { it.statusCode in 200..399 }
val failed       = results.filter { it.statusCode !in 200..399 }
val latencies    = successful.map { it.latencyMs }.sorted()
val instanceHits = results.groupBy { it.serverInstance }
    .mapValues { (_, v) -> v.size }
    .toSortedMap()

val avgLatency = if (latencies.isNotEmpty()) latencies.average().roundToInt() else 0
val p50 = if (latencies.isNotEmpty()) latencies[(latencies.size * 0.50).toInt()] else 0
val p95 = if (latencies.isNotEmpty()) latencies[(latencies.size * 0.95).toInt()] else 0
val p99 = if (latencies.isNotEmpty()) latencies[(latencies.size * 0.99).toInt()] else 0

// ── Print report ──────────────────────────────────────────────────────────────

println("""

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  RESULTS  ($mode)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  Total requests : $totalReqs
  Successful     : ${successful.size}
  Failed         : ${failed.size}
  Total time     : ${totalTime.inWholeMilliseconds}ms
  Throughput     : ${"%.1f".format(totalReqs / (totalTime.inWholeMilliseconds / 1000.0))} req/s

  Latency (successful requests only):
    avg : ${avgLatency}ms
    p50 : ${p50}ms
    p95 : ${p95}ms
    p99 : ${p99}ms

  Traffic distribution across instances:
""".trimIndent())

instanceHits.forEach { (instance, count) ->
    val pct   = (count.toDouble() / totalReqs * 100).roundToInt()
    val bar   = "█".repeat(pct / 2)
    println("    %-30s %4d requests  (%3d%%)  %s".format(instance, count, pct, bar))
}

if (failed.isNotEmpty()) {
    println("""
  
  Failed requests:
    ${failed.take(5).joinToString("\n    ") { "status=${it.statusCode} error=${it.error}" }}
    ${if (failed.size > 5) "... and ${failed.size - 5} more" else ""}
""".trimIndent())
}

println("""
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  CHECK-IN QUESTIONS — think about these before check-in B:

  1. Is the traffic evenly distributed? If not, why might that be?
  2. Run the script again after switching nginx.conf to least_conn.
     What changed in the distribution? What changed in the latency?
  3. Now stop one instance:
       docker compose stop link-service-2
     Run the script again. What happened? Did NGINX handle it gracefully?
     Start the instance back up:
       docker compose start link-service-2
     Run once more. How quickly did NGINX recover?

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
""".trimIndent())
