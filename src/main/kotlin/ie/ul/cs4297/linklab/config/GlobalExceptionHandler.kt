package ie.ul.cs4297.linklab.config

import ie.ul.cs4297.linklab.model.ErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Catches exceptions thrown by controllers and converts them into
 * consistent JSON error responses instead of Spring's default HTML error page.
 *
 * WEEK 3 EXPLORATION (Option 4):
 * Replace ErrorResponse with RFC 7807 Problem Details.
 * Spring 6 has built-in support: ProblemDetail and ErrorResponseException.
 * See: https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/ProblemDetail.html
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    /**
     * Handles @Valid validation failures on request bodies.
     * Returns 400 Bad Request with the first validation error message.
     */
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val message = ex.bindingResult.fieldErrors
            .firstOrNull()?.defaultMessage ?: "Validation failed"
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("VALIDATION_ERROR", message, 400))
    }

    /**
     * Handles malformed or missing JSON request bodies (e.g. a required
     * non-nullable field is absent). Thrown during deserialization, before
     * @Valid runs, so it needs its own handler rather than falling through
     * to the generic 500 handler below.
     */
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(ex: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("VALIDATION_ERROR", "Malformed or missing request body", 400))
    }

    /**
     * Handles @PreAuthorize denials (e.g. a ROLE_USER token hitting an
     * admin-only endpoint). Needs its own handler for the same reason as
     * handleUnreadable() above: without one, this — like every other
     * exception — falls through to the generic 500 handler below instead
     * of the 403 the caller actually needs. Spring Security's own
     * ExceptionTranslationFilter would normally convert this to 403, but
     * it runs in the servlet filter chain, upstream of where @PreAuthorize's
     * AOP proxy actually throws — by the time it throws, execution is
     * already inside DispatcherServlet's handler invocation, which resolves
     * against @RestControllerAdvice handlers here, not the filter chain.
     */
    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(ex: AccessDeniedException): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse("FORBIDDEN", "You do not have permission to access this resource", 403))
    }

    /**
     * Catches any unhandled exception and returns 500 Internal Server Error.
     * IMPORTANT: In production you would log the full exception here.
     * Never expose internal stack traces in API responses.
     *
     * NOTE: NotImplementedError (thrown by TODO() in stub methods) is an
     * Error, not an Exception. The servlet container wraps Errors thrown
     * from a controller method before Spring's exception resolver ever sees
     * them, so the dedicated handleNotImplemented() handler below never
     * actually matches — this generic handler always wins first. Checking
     * the cause here is what makes the 501 response work in practice.
     */
    @ExceptionHandler(Exception::class)
    fun handleGeneral(ex: Exception): ResponseEntity<ErrorResponse> {
        if (ex.cause is NotImplementedError) {
            return ResponseEntity
                .status(HttpStatus.NOT_IMPLEMENTED)
                .body(ErrorResponse("NOT_IMPLEMENTED", "This feature is not yet implemented", 501))
        }
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred", 500))
    }

    /**
     * Catches NotImplementedError thrown by TODO() in optional task stubs,
     * for the rare case it reaches Spring unwrapped (e.g. thrown directly
     * by code Spring's dispatcher doesn't mediate).
     * Returns 501 Not Implemented so students get a clear JSON response
     * rather than Spring's white-label error page.
     */
    @ExceptionHandler(NotImplementedError::class)
    fun handleNotImplemented(ex: NotImplementedError): ResponseEntity<ErrorResponse> {
        return ResponseEntity
            .status(HttpStatus.NOT_IMPLEMENTED)
            .body(ErrorResponse("NOT_IMPLEMENTED", "This feature is not yet implemented", 501))
    }
}
