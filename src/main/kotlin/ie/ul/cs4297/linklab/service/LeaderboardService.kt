package ie.ul.cs4297.linklab.service

import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service

/**
 * Leaderboard service using a Redis Sorted Set.
 * Week 4 Optional Task 1 solution — complete, do not modify.
 *
 * Redis Sorted Set key: linklab:leaderboard
 * Each link's code is a member, its click count is the score.
 */
@Service
class LeaderboardService(private val redisTemplate: StringRedisTemplate) {

    private val log = LoggerFactory.getLogger(LeaderboardService::class.java)

    companion object {
        const val LEADERBOARD_KEY = "linklab:leaderboard"
    }

    fun increment(code: String) {
        try {
            redisTemplate.opsForZSet().incrementScore(LEADERBOARD_KEY, code, 1.0)
        } catch (e: Exception) {
            log.warn("Failed to increment leaderboard for code={}: {}", code, e.message)
        }
    }

    fun getTopLinks(limit: Int = 10): List<Pair<String, Long>> {
        return try {
            redisTemplate.opsForZSet()
                .reverseRangeWithScores(LEADERBOARD_KEY, 0, (limit - 1).toLong())
                ?.map { it.value!! to it.score!!.toLong() }
                ?: emptyList()
        } catch (e: Exception) {
            log.warn("Failed to get leaderboard: {}", e.message)
            emptyList()
        }
    }

    fun getScore(code: String): Long {
        return try {
            redisTemplate.opsForZSet().score(LEADERBOARD_KEY, code)?.toLong() ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
}
