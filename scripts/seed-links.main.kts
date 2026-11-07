#!/usr/bin/env kotlin

/**
 * LinkLab Link Creation Load Test
 * CS4297 Applied System Design — Week 6, Part A.5
 *
 * Fires N concurrent POST /api/links requests to simulate a burst of
 * link creation traffic. Used to demonstrate synchronous fan-out pain
 * (before Kafka) and async fan-out improvement (after Kafka).
 *
 * Usage:
 *   # Run BEFORE implementing Kafka (baseline):
 *   kotlinc -script scripts/seed-links.main.kts -- --requests 200 --concurrency 50
 *
 *   # Run AFTER implementing Kafka (comparison):
 *   kotlinc -script scripts/seed-links.main.kts -- --requests 200 --concurrency 50
 *
 * Watch Grafana at http://localhost:3000 during each run.
 * Compare: error rate, p99 latency, active DB connections.
 */

@file:DependsOn("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")

import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.time.measureTime

val argMap = args.toList()
    .chunked(2)
    .filter { it.size == 2 && it[0].startsWith("--") }
    .associate { (k, v) -> k.removePrefix("--") to v }

val totalReqs   = argMap["requests"]?.toInt()     ?: 200
val concurrency = argMap["concurrency"]?.toInt()  ?: 50
val baseUrl     = argMap["url"]                   ?: "http://localhost:8080"

val successCount = AtomicInteger(0)
val errorCount   = AtomicInteger(0)
val latencies    = mutableListOf<Long>()
val mu           = java.util.concurrent.locks.ReentrantLock()

println("""
╔══════════════════════════════════════════════════════╗
║     LinkLab Link Creation Load Test — Week 6         ║
╚══════════════════════════════════════════════════════╝

  Target      : $baseUrl/api/links
  Requests    : $totalReqs
  Concurrency : $concurrency threads

  Sending requests... (watch Grafana at http://localhost:3000)
""".trimIndent())

fun postLink(i: Int): Pair<Boolean, Long> {
    val start = System.currentTimeMillis()
    return try {
        val conn = URI("$baseUrl/api/links").toURL().openConnection() as HttpURLConnection
        conn.apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        val body = """{"url":"https://example.com/load-test/$i"}"""
        conn.outputStream.write(body.toByteArray())
        val ok = conn.responseCode in 200..299
        conn.disconnect()
        Pair(ok, System.currentTimeMillis() - start)
    } catch (e: Exception) {
        Pair(false, System.currentTimeMillis() - start)
    }
}

val elapsed = measureTime {
    runBlocking {
        val dispatcher = Dispatchers.IO.limitedParallelism(concurrency)
        (1..totalReqs).map { i ->
            async(dispatcher) {
                val (ok, latency) = postLink(i)
                if (ok) successCount.incrementAndGet() else errorCount.incrementAndGet()
                mu.lock()
                try { latencies.add(latency) } finally { mu.unlock() }
                if ((successCount.get() + errorCount.get()) % 50 == 0)
                    print("  ${successCount.get() + errorCount.get()}/$totalReqs...\r")
            }
        }.awaitAll()
    }
}

val sorted = latencies.sorted()
val avg  = latencies.average().roundToInt()
val p50  = sorted[(sorted.size * 0.50).toInt()]
val p95  = sorted[(sorted.size * 0.95).toInt()]
val p99  = sorted[(sorted.size * 0.99).toInt()]
val throughput = "%.1f".format(totalReqs / (elapsed.inWholeMilliseconds / 1000.0))

println("""

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  RESULTS
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  Requests    : $totalReqs
  Success     : ${successCount.get()}
  Errors      : ${errorCount.get()} (${(errorCount.get() * 100.0 / totalReqs).roundToInt()}%)
  Throughput  : $throughput req/s
  Total time  : ${elapsed.inWholeMilliseconds}ms

  Latency (successful requests):
    avg : ${avg}ms
    p50 : ${p50}ms
    p95 : ${p95}ms
    p99 : ${p99}ms

  Record these numbers. Run again after implementing Kafka
  and compare. You should see:
    Before Kafka: high p99, possible errors (ES/Redis contention)
    After Kafka:  p99 < 20ms, zero errors (MySQL write only)

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
""".trimIndent())
