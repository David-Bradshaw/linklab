package ie.ul.cs4297.linklab

import ie.ul.cs4297.linklab.config.GlobalExceptionHandler
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException

/**
 * Unit tests for GlobalExceptionHandler — no Spring context needed, since
 * its handler methods are plain functions with no dependencies.
 *
 * These guard behaviors that are easy to silently break, and that nothing
 * else in the suite checks:
 *   1. NotImplementedError (thrown by TODO() in stub methods) must map to
 *      501, not the generic 500. This only works because handleGeneral()
 *      checks ex.cause — see the comment on that method for why the
 *      dedicated handleNotImplemented() handler alone isn't enough: the
 *      servlet container wraps Errors thrown from a controller method
 *      before Spring's exception resolver ever sees the original
 *      NotImplementedError, so the wrapped form is what handleGeneral()
 *      actually receives in practice.
 *   2. AccessDeniedException (thrown by @PreAuthorize denials) must map to
 *      403, not the generic 500 — without its own handler it's just another
 *      Exception subtype the catch-all swallows. This one isn't wrapped
 *      (unlike NotImplementedError, it's a real Exception, not an Error),
 *      so a dedicated handler is all that's needed; Spring picks the more
 *      specific match over the generic one automatically.
 *   3. A plain, unrelated exception still maps to 500 as before.
 */
class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun `handleGeneral returns 500 for a plain exception`() {
        val response = handler.handleGeneral(RuntimeException("boom"))
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.statusCode)
        assertEquals("INTERNAL_ERROR", response.body?.error)
        assertEquals(500, response.body?.status)
    }

    @Test
    fun `handleGeneral returns 501 when the cause is NotImplementedError`() {
        // This is the shape the servlet container actually produces when a
        // controller method throws TODO(): the original NotImplementedError
        // (an Error, not an Exception) arrives wrapped as the cause of a
        // generic Exception, not as the exception itself.
        val wrapped = Exception("Handler dispatch failed", NotImplementedError("stub"))
        val response = handler.handleGeneral(wrapped)
        assertEquals(HttpStatus.NOT_IMPLEMENTED, response.statusCode)
        assertEquals("NOT_IMPLEMENTED", response.body?.error)
        assertEquals(501, response.body?.status)
    }

    @Test
    fun `handleNotImplemented returns 501 for an unwrapped NotImplementedError`() {
        val response = handler.handleNotImplemented(NotImplementedError("stub"))
        assertEquals(HttpStatus.NOT_IMPLEMENTED, response.statusCode)
        assertEquals("NOT_IMPLEMENTED", response.body?.error)
    }

    @Test
    fun `handleAccessDenied returns 403`() {
        val response = handler.handleAccessDenied(AccessDeniedException("Access is denied"))
        assertEquals(HttpStatus.FORBIDDEN, response.statusCode)
        assertEquals("FORBIDDEN", response.body?.error)
        assertEquals(403, response.body?.status)
    }
}
