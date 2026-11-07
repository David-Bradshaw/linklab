package ie.ul.cs4297.linklab.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

/**
 * Spring Security configuration.
 * Week 7 — provided complete, do not modify.
 *
 * THINK ABOUT:
 *   - Why is SessionCreationPolicy.STATELESS set? What does this mean
 *     for horizontal scaling behind NGINX?
 *   - Why are GET /{code} and GET /api/links/search public?
 *     What would break if they required auth?
 *   - CORS is configured to allow the frontend on port 3001.
 *     What is CORS and why is it needed here?
 *   - @EnableMethodSecurity enables @PreAuthorize on controller methods.
 *     Without it, @PreAuthorize annotations are silently ignored.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig(
    private val jwtAuthFilter: JwtAuthFilter,
    private val oauth2SuccessHandler: OAuth2SuccessHandler
) {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .cors { it.configurationSource(corsConfigurationSource()) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    // Public endpoints — no token needed
                    .requestMatchers("/api/auth/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/{code}").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/links/search").permitAll()
                    .requestMatchers("/actuator/**").permitAll()
                    // Everything else requires authentication
                    .anyRequest().authenticated()
            }
            // Without this, an unauthenticated request to any protected endpoint
            // (e.g. POST /api/links with no/expired token) falls back to
            // oauth2Login()'s default entry point below — a 302 redirect all the
            // way to GitHub's real login page. Fine for a browser clicking
            // "Continue with GitHub", wrong for a stateless JSON API: the
            // frontend's fetch() would follow the redirect and get GitHub's HTML
            // back instead of the 401 it's expecting (see client.ts's 401
            // handling). This makes API requests get a clean 401 JSON body
            // instead, while /oauth2/authorization/github itself (the explicit
            // "Continue with GitHub" link) is unaffected — it's handled directly
            // by the OAuth2 login filter, not by this entry point.
            .exceptionHandling { it.authenticationEntryPoint { _, response, _ ->
                response.status = 401
                response.contentType = MediaType.APPLICATION_JSON_VALUE
                response.writer.write(
                    """{"error":"UNAUTHORIZED","message":"Authentication required","status":401}"""
                )
            } }
            .oauth2Login { oauth2 ->
                oauth2.successHandler(oauth2SuccessHandler)
            }
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)
        return http.build()
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun authenticationManager(config: AuthenticationConfiguration): AuthenticationManager =
        config.authenticationManager

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val config = CorsConfiguration().apply {
            allowedOrigins = listOf("http://localhost:3001")
            allowedMethods = listOf("GET", "POST", "PUT", "DELETE", "OPTIONS")
            allowedHeaders = listOf("*")
            allowCredentials = true
        }
        return UrlBasedCorsConfigurationSource().apply {
            registerCorsConfiguration("/**", config)
        }
    }
}
