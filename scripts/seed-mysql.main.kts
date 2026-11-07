#!/usr/bin/env kotlin

/**
 * LinkLab MySQL Click Event Seeder
 * CS4297 Applied System Design — Week 4, Part A
 *
 * Inserts rows into the click_events_sql table via the LinkLab API
 * to simulate high write load and demonstrate MySQL pain points.
 *
 * Usage:
 *   # Make sure the app is running first (./gradlew bootRun)
 *   # Create a short link and note the code:
 *   curl -s -X POST http://localhost:8080/api/links \
 *        -H "Content-Type: application/json" \
 *        -d '{"url":"https://www.ul.ie"}'
 *
 *   # Seed with default 50,000 clicks:
 *   kotlinc -script scripts/seed-mysql.main.kts -- --code abc123
 *
 *   # Or specify count and concurrency:
 *   kotlinc -script scripts/seed-mysql.main.kts -- --code abc123 --rows 10000 --concurrency 50
 *
 * WEEK 4 PART A:
 *   Run this script THREE times with different settings and observe:
 *
 *   Run 1 — baseline (index present, 50k rows):
 *     kotlinc -script scripts/seed-mysql.main.kts -- --code <code> --rows 50000 --concurrency 10
 *
 *   Run 2 — high concurrency (feel the connection pool pain):
 *     kotlinc -script scripts/seed-mysql.main.kts -- --code <code> --rows 50000 --concurrency 100
 *
 *   Run 3 — after commenting out the @Index in ClickEventSql and restarting:
 *     kotlinc -script scripts/seed-mysql.main.kts -- --code <code> --rows 50000 --concurrency 10
 *
 *   Compare the throughput and error rates across all three runs.
 */

@file:DependsOn("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")

import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.time.measureTime

// ── Parse arguments ───────────────────────────────────────────────────────────
val argMap = args.toList()
    .chunked(2)
    .filter { it.size == 2 && it[0].startsWith("--") }
    .associate { (k, v) -> k.removePrefix("--") to v }

val code        = argMap["code"]        ?: error("Usage: --code <short-code>")
val totalRows   = argMap["rows"]?.toInt()        ?: 50_000
val concurrency = argMap["concurrency"]?.toInt() ?: 10
val baseUrl     = argMap["url"]         ?: "http://localhost:8080"

val successCount = AtomicInteger(0)
val errorCount   = AtomicInteger(0)

println("""
╔══════════════════════════════════════════════════════╗
║        LinkLab MySQL Seeder — Week 4 Part A          ║
╚══════════════════════════════════════════════════════╝

  Target     : $baseUrl/api/internal/clicks/$code
  Rows       : $totalRows
  Concurrency: $concurrency threads

  Inserting rows...
""".trimIndent())

fun postClick(url: String): Boolean {
    return try {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.apply {
            requestMethod = "POST"
            connectTimeout = 5_000
            readTimeout = 5_000
        }
        val ok = conn.responseCode in 200..299
        conn.disconnect()
        ok
    } catch (e: Exception) {
        false
    }
}

val elapsed = measureTime {
    runBlocking {
        val dispatcher = Dispatchers.IO.limitedParallelism(concurrency)
        (1..totalRows).map {
            async(dispatcher) {
                val ok = postClick("$baseUrl/api/internal/clicks/$code")
                if (ok) successCount.incrementAndGet() else errorCount.incrementAndGet()
                if ((successCount.get() + errorCount.get()) % 5000 == 0) {
                    print("  ${successCount.get() + errorCount.get()}/$totalRows...\r")
                }
            }
        }.awaitAll()
    }
}

val throughput = (totalRows / (elapsed.inWholeMilliseconds / 1000.0)).roundToInt()

println("""

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  SEEDER RESULTS
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

  Inserted  : ${successCount.get()} rows
  Errors    : ${errorCount.get()}
  Time      : ${elapsed.inWholeMilliseconds}ms
  Throughput: $throughput rows/sec

  NEXT STEPS:
  1. Run the count query:
     curl http://localhost:8080/api/internal/clicks/$code/count

  2. Run the total-across-all-links query:
     curl http://localhost:8080/api/internal/clicks/count-all

  3. Note the latency of each — then repeat after switching to DynamoDB in Part B.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
""".trimIndent())
