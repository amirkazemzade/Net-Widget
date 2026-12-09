package me.amirkazemzade.netwidget

import me.amirkazemzade.netwidget.data.utils.JwtUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class JwtUtilsTest {

    private fun buildJwt(expSeconds: Long?): String {
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payloadJson = if (expSeconds != null) {
            """{"token_type":"access","exp":$expSeconds,"user_id":1}"""
        } else {
            """{"token_type":"access","user_id":1}"""
        }
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payloadJson.toByteArray())
        return "$header.$payload.sig"
    }

    @Test
    fun `extractExpSeconds parses numeric exp claim`() {
        val jwt = buildJwt(1_800_000_000L)
        assertEquals(1_800_000_000L, JwtUtils.extractExpSeconds(jwt))
    }

    @Test
    fun `extractExpSeconds returns null for malformed or missing exp`() {
        assertNull(JwtUtils.extractExpSeconds("not-a-jwt"))
        assertNull(JwtUtils.extractExpSeconds(buildJwt(null)))
    }

    @Test
    fun `isTokenExpiringSoon respects 60s skew buffer`() {
        val now = 1_700_000_000L
        assertTrue(JwtUtils.isTokenExpiringSoon(buildJwt(now - 1), skewSeconds = 60L, nowSeconds = now))
        assertTrue(JwtUtils.isTokenExpiringSoon(buildJwt(now + 60), skewSeconds = 60L, nowSeconds = now))
        assertFalse(JwtUtils.isTokenExpiringSoon(buildJwt(now + 61), skewSeconds = 60L, nowSeconds = now))
        assertTrue(JwtUtils.isTokenExpiringSoon("", skewSeconds = 60L, nowSeconds = now))
    }
}
