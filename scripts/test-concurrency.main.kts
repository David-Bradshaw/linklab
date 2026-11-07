#!/usr/bin/env kotlin

/**
 * LinkLab Concurrency Test — Optional Task 2
 * CS4297 Applied System Design — Week 4
 *
 * Fires N concurrent increment requests at two endpoints:
 *   POST /api/optional/counter/{code}/optimistic   (WATCH/MULTI/EXEC)
 *   POST /api/optional/counter/{code}/lock         (SETNX distributed lock)
 *
 * Then reads the final count and compares against N.
 * If count < N, some increments were lost — a concurrency bug.
 *
 * Usage:
 *   kotlinc -script scripts/test-concurrency.main.kts -- --code abc123
 *   kotlinc -script scripts/test-concurrency.main.kts -- --code abc123 --requests 500 --concurrency 50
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

val code        = argMap["code"]          ?: error("Usage: --code <short-code>")
val totalReqs   = argMap["requests"]?.toInt()     ?: 200
val concurrency = argMap["concurrency"]?.toInt()  ?: 20
val baseUrl     = argMap["url"]           ?: "http://localhost:8080"

fun post(url: String): Boolean {
    return try {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 5_000
        conn.readTimeout = 5_000
        val ok = conn.responseCode in 200..299
        conn.disconnect()
        ok
    } catch (e: Exception) { false }
}

fun get(url: String): String {
    return try {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 5_000
        val text = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        text
    } catch (e: Exception) { "error" }
}

fun runTest(label: String, endpoint: String): Pair<Long, Int> {
    // Reset counter first
    post("$baseUrl/api/optional/counter/$code/reset")

    val errors = AtomicInteger(0)
    val elapsed = measureTime {
        runBlocking {
            val dispatcher = Dispatchers.IO.limitedParallelism(concurrency)
            (1..totalReqs).map {
                async(dispatcher) {
                    if (!post("$baseUrl/api/optional/counter/$code/$endpoint"))
                        errors.incrementAndGet()
                }
            }.awaitAll()
        }
    }

    val finalCount = get("$baseUrl/api/optional/counter/$code/count")
        .trim().toLongOrNull() ?: -1L

    println("""
  [$label]
    Requests sent : $totalReqs
    Errors        : ${errors.get()}
    Final count   : $finalCount  (expected $totalReqs)
    Lost updates  : ${totalReqs - finalCount}
    Time          : ${elapsed.inWholeMilliseconds}ms
    Throughput    : ${"%.0f".format(totalReqs / (elapsed.inWholeMilliseconds / 1000.0))} req/s
    """.trimIndent())

    return Pair(finalCount, errors.get())
}

println("""
╔══════════════════════════════════════════════════════╗
║     LinkLab Concurrency Test — Optional Task 2       ║
╚══════════════════════════════════════════════════════╝

  Code        : $code
  Requests    : $totalReqs
  Concurrency : $concurrency threads

""".trimIndent())

runTest("Optimistic locking (WATCH/MULTI/EXEC)", "optimistic")
println()
runTest("Pessimistic locking (SETNX distributed lock)", "lock")

println("""

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  QUESTIONS TO ANSWER:

  1. Did either implementation lose updates (final count < $totalReqs)?
  2. Which was faster? Which had fewer errors?
  3. Try increasing --concurrency to 100. Does behaviour change?
  4. Why does Redis INCR not need either approach?
  5. How would you implement optimistic locking in DynamoDB?
     (Hint: search for "DynamoDB condition expressions")
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
""".trimIndent())
