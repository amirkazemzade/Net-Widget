package me.amirkazemzade.netwidget.data.utils

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.Base64

/**
 * Lightweight JWT payload decoder for checking `exp` claims without external JWT libraries.
 */
object JwtUtils {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Extracts the numeric `exp` claim (epoch seconds) from a JWT, or `null` if malformed.
     */
    fun extractExpSeconds(jwt: String): Long? {
        val parts = jwt.split(".")
        if (parts.size < 2) return null
        return runCatching {
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadJson = payloadBytes.toString(Charsets.UTF_8)
            json.parseToJsonElement(payloadJson)
                .jsonObject["exp"]
                ?.jsonPrimitive
                ?.longOrNull
        }.getOrNull()
    }

    /**
     * Returns `true` if [jwt] is malformed, missing `exp`, or expires within [skewSeconds].
     */
    fun isTokenExpiringSoon(
        jwt: String,
        skewSeconds: Long = 60L,
        nowSeconds: Long = System.currentTimeMillis() / 1000L,
    ): Boolean {
        if (jwt.isBlank()) return true
        val exp = extractExpSeconds(jwt) ?: return true
        return exp <= nowSeconds + skewSeconds
    }
}
