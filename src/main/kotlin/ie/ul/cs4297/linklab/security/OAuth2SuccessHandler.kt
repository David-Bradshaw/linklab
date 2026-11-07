package ie.ul.cs4297.linklab.security

import ie.ul.cs4297.linklab.auth.User
import ie.ul.cs4297.linklab.auth.UserRepository
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.security.web.authentication.AuthenticationSuccessHandler
import org.springframework.stereotype.Component

/**
 * Handles successful GitHub OAuth2 login.
 * Week 7 — provided complete, do not modify.
 *
 * After GitHub authenticates the user, this handler:
 *   1. Extracts the GitHub username from the OAuth2 user attributes
 *   2. Creates a LinkLab user in MySQL if they don't exist yet
 *   3. Issues a JWT (same format as username/password login)
 *   4. Redirects to the frontend dashboard with the token in the URL
 *
 * THINK ABOUT:
 *   - GitHub authenticated the user. We trust GitHub's assertion.
 *     What could go wrong with this trust? What is the threat model?
 *   - The JWT is passed in the URL fragment (#token=...). Why a fragment
 *     rather than a query parameter? What are the security implications?
 *   - New GitHub users are created as ROLE_USER. How would you
 *     promote someone to ROLE_ADMIN?
 */
@Component
class OAuth2SuccessHandler(
    private val jwtUtil: JwtUtil,
    private val userRepository: UserRepository,
    @Value("\${linklab.frontend-url:http://localhost:3001}") private val frontendUrl: String
) : AuthenticationSuccessHandler {

    override fun onAuthenticationSuccess(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication
    ) {
        val oauth2User = authentication.principal as OAuth2User
        val githubLogin = oauth2User.getAttribute<String>("login")
            ?: oauth2User.getAttribute<String>("name")
            ?: "github-user"

        val username = "github:$githubLogin"

        // Create user in MySQL if first login
        if (!userRepository.existsByUsername(username)) {
            userRepository.save(User(
                username = username,
                password = "",   // no password — GitHub is the identity provider
                role = "ROLE_USER"
            ))
        }

        val user = userRepository.findByUsername(username).orElseThrow()
        val token = jwtUtil.generate(user.username, user.role)

        // Redirect to frontend with token in URL fragment
        // Fragment (#) is not sent to server — reduces token leakage in logs
        response.sendRedirect("$frontendUrl/dashboard#token=$token")
    }
}
