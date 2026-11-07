package ie.ul.cs4297.linklab.model

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

/**
 * Request body for POST /api/links
 *
 * WEEK 3 TASK: The URL validation below uses a basic pattern.
 * - Is this validation strict enough? What URLs would it allow that you wouldn't want?
 * - What would happen if a user sends an empty JSON body {}?
 * - What HTTP status code should the API return for a validation failure?
 */
data class ShortenRequest(
    @field:NotBlank(message = "URL must not be blank")
    @field:Pattern(
        regexp = "^https?://.*",
        message = "URL must start with http:// or https://"
    )
    val url: String
)

/**
 * Response body for POST /api/links
 */
data class ShortenResponse(
    val code: String,
    val shortUrl: String,
    val originalUrl: String
)

/**
 * Standard error response — used by the global exception handler.
 *
 * WEEK 3 EXPLORATION (Option 4): Replace this with RFC 7807 Problem Details format.
 * See: https://datatracker.ietf.org/doc/html/rfc7807
 */
data class ErrorResponse(
    val error: String,
    val message: String,
    val status: Int
)

data class StatsResponse(
    val code: String,
    val originalUrl: String,
    val totalClicks: Long
)
