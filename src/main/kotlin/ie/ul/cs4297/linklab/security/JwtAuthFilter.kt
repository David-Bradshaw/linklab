package ie.ul.cs4297.linklab.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * JWT authentication filter.
 * Week 7 — provided complete, do not modify.
 *
 * Intercepts every request, extracts the Bearer token from the
 * Authorization header, validates it, and sets the authentication
 * in the Spring Security context.
 *
 * THINK ABOUT:
 *   - This filter runs before every request. Where in the filter chain
 *     does it sit relative to Spring Security's other filters?
 *   - What happens if the token is expired? What if it has been tampered with?
 *   - Why does this filter not query the database to check if the user
 *     still exists? What are the tradeoffs of that decision?
 */
@Component
class JwtAuthFilter(private val jwtUtil: JwtUtil) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain
    ) {
        val header = request.getHeader("Authorization")
        if (header != null && header.startsWith("Bearer ")) {
            val token = header.removePrefix("Bearer ")
            if (jwtUtil.validate(token)) {
                val auth = UsernamePasswordAuthenticationToken(
                    jwtUtil.username(token),
                    null,
                    listOf(SimpleGrantedAuthority(jwtUtil.role(token)))
                )
                SecurityContextHolder.getContext().authentication = auth
            }
        }
        chain.doFilter(request, response)
    }
}
