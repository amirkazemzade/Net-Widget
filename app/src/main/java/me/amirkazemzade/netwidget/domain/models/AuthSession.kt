package me.amirkazemzade.netwidget.domain.models

import kotlinx.serialization.Serializable

/**
 * Persisted JWT & subscription session for the `app.shatelmobile.ir` API.
 */
@Serializable
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val sid: String,
    val fiscalId: String? = null,
    val channelType: String = "pwa",
)
