package ie.ul.cs4297.linklab.auth

import ie.ul.cs4297.linklab.model.ErrorResponse
import ie.ul.cs4297.linklab.security.JwtUtil
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*

/**
 * Authentication endpoints.
 * Week 7 — provided complete, do not modify.
 *
 * POST /api/auth/register  — create a new user, return JWT
 * POST /api/auth/login     — validate credentials, return JWT
 * GET  /api/auth/me        — return current user info
 */
@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtUtil: JwtUtil
) {

    /**
     * Register a new user and return a JWT.
     *
     * THINK ABOUT:
     *   - What HTTP status code should you return if the username is already taken?
     *   - Should the client be allowed to self-assign ROLE_ADMIN? Why or why not?
     *     What would you do differently in production?
     */
    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterRequest): ResponseEntity<Any> {
        if (userRepository.existsByUsername(request.username)) {
            return ResponseEntity.status(409)
                .body(ErrorResponse("CONFLICT", "Username already taken", 409))
        }
        val hashed = passwordEncoder.encode(request.password)
        val user = userRepository.save(User(username = request.username, password = hashed, role = request.role))
        val token = jwtUtil.generate(user.username, user.role)
        return ResponseEntity.ok(AuthResponse(token, user.username, user.role, jwtUtil.expiresIn()))
    }

    /**
     * Authenticate a user and return a JWT.
     *
     * THINK ABOUT:
     *   - Why return the same error message for "user not found" and "wrong password"?
     *   - What is a timing attack and why does BCrypt's matches() help prevent it?
     *   - What should happen after 5 failed login attempts?
     */
    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<Any> {
        val user = userRepository.findByUsername(request.username).orElse(null)
        if (user == null || !passwordEncoder.matches(request.password, user.password)) {
            return ResponseEntity.status(401)
                .body(ErrorResponse("UNAUTHORIZED", "Invalid username or password", 401))
        }
        val token = jwtUtil.generate(user.username, user.role)
        return ResponseEntity.ok(AuthResponse(token, user.username, user.role, jwtUtil.expiresIn()))
    }

    /**
     * Return current authenticated user info.
     * Already implemented — uses Spring Security context.
     */
    @GetMapping("/me")
    fun me(principal: java.security.Principal): ResponseEntity<Map<String, String>> =
        ResponseEntity.ok(mapOf("username" to principal.name))
}
