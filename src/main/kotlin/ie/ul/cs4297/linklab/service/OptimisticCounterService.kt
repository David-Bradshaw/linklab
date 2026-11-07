package ie.ul.cs4297.linklab.service

import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

/**
 * Optimistic and pessimistic locking implementations using Redis.
 * Week 4 Optional Task 2 solution — complete, do not modify.
 *
 * THINK ABOUT (for your own understanding):
 *   - Which approach performs better under low contention? High contention?
 *   - Why does Redis INCR not need either approach?
 *   - How would you solve the same problem in DynamoDB?
 *     (Hint: DynamoDB condition expressions)
 */
@Service
class OptimisticCounterService(private val redisTemplate: StringRedisTemplate) {

    private val log = LoggerFactory.getLogger(OptimisticCounterService::class.java)

    companion object {
        const val COUNTER_PREFIX = "linklab:counter:"
        const val LOCK_PREFIX = "linklab:lock:"
        const val MAX_RETRIES = 3
    }

    /**
     * Increment using Redis WATCH/MULTI/EXEC (optimistic locking).
     * If another client modifies the key between WATCH and EXEC,
     * the transaction is aborted and retried up to MAX_RETRIES times.
     */
    fun incrementWithOptimisticLock(code: String): Long? {
        val key = "$COUNTER_PREFIX$code"
        repeat(MAX_RETRIES) {
            try {
                val result = redisTemplate.execute { connection ->
                    connection.watch(key.toByteArray())
                    val current = connection.stringCommands()
                        .get(key.toByteArray())
                        ?.toString(Charsets.UTF_8)?.toLongOrNull() ?: 0L
                    connection.multi()
                    connection.stringCommands().set(
                        key.toByteArray(),
                        (current + 1).toString().toByteArray()
                    )
                    connection.exec()
                }
                if (result != null) {
                    return getCount(code)
                }
            } catch (e: Exception) {
                log.warn("Optimistic lock retry {}: {}", it + 1, e.message)
            }
        }
        return null
    }

    /**
     * Increment using SETNX distributed lock (pessimistic locking).
     * Acquires a 5-second expiring lock before incrementing.
     */
    fun incrementWithDistributedLock(code: String): Long? {
        val lockKey = "$LOCK_PREFIX$code"
        val counterKey = "$COUNTER_PREFIX$code"
        val acquired = redisTemplate.opsForValue()
            .setIfAbsent(lockKey, "1", Duration.ofSeconds(5))
        if (acquired != true) {
            log.warn("Could not acquire lock for code={}", code)
            return null
        }
        return try {
            redisTemplate.opsForValue().increment(counterKey)
        } catch (e: Exception) {
            log.warn("Failed to increment counter: {}", e.message)
            null
        } finally {
            redisTemplate.delete(lockKey)
        }
    }

    fun getCount(code: String): Long {
        val value = redisTemplate.opsForValue().get("$COUNTER_PREFIX$code")
        return value?.toLongOrNull() ?: 0L
    }
}
