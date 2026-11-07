package ie.ul.cs4297.linklab.security

import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.Date
import javax.crypto.SecretKey

/**
 * JWT utility for generating and validating tokens.
 * Week 7 — provided complete, do not modify.
 *
 * THINK ABOUT:
 *   - The secret is read from application.properties. What happens if it
 *     is committed to git? (Never commit secrets — use environment variables
 *     or a secrets manager in production.)
 *   - What is the expiry time set to? Try changing it to 60 seconds,
 *     make a request, wait, then retry. What HTTP status do you get?
 *   - What is in the token payload (claims)? Open jwt.io and paste your
 *     token — what can you read without the secret?
 *   - Can you change your role by editing the token? Try it.
 *     Why doesn't it work?
 */
@Component
class JwtUtil(
    @Value("\${linklab.jwt.secret}") private val secret: String,
    @Value("\${linklab.jwt.expiry-seconds:3600}") private val expirySeconds: Long
) {
    private val key: SecretKey by lazy {
        Keys.hmacShaKeyFor(secret.toByteArray())
    }

    fun generate(username: String, role: String): String =
        Jwts.builder()
            .subject(username)
            .claim("role", role)
            .issuedAt(Date())
            .expiration(Date(System.currentTimeMillis() + expirySeconds * 1000))
            .signWith(key)
            .compact()

    fun validate(token: String): Boolean = runCatching {
        claims(token)
        true
    }.getOrDefault(false)

    fun username(token: String): String = claims(token).subject

    fun role(token: String): String = claims(token)["role"] as String

    fun expiresIn(): Long = expirySeconds

    private fun claims(token: String): Claims =
        Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload
}
