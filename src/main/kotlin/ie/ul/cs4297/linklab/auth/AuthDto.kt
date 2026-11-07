package ie.ul.cs4297.linklab.auth

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class RegisterRequest(
    @field:NotBlank(message = "Username must not be blank")
    @field:Size(min = 3, max = 50, message = "Username must be 3-50 characters")
    val username: String,

    @field:NotBlank(message = "Password must not be blank")
    @field:Size(min = 8, message = "Password must be at least 8 characters")
    val password: String,

    val role: String = "ROLE_USER"   // ROLE_USER or ROLE_ADMIN
)

data class LoginRequest(
    @field:NotBlank val username: String,
    @field:NotBlank val password: String
)

data class AuthResponse(
    val token: String,
    val username: String,
    val role: String,
    val expiresIn: Long   // seconds
)
