package me.amirkazemzade.netwidget.data.models.requests

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PreLoginRequestBody(
    @SerialName("fiscal_id") val fiscalId: String,
    @SerialName("captcha_input_value") val captchaInputValue: String = "-",
    @SerialName("captcha_key") val captchaKey: String = "-",
    val language: String = "fa",
    @SerialName("app_version") val appVersion: String = "44",
    @SerialName("channel_type") val channelType: String = "pwa",
)

@Serializable
data class LoginUserRequestBody(
    @SerialName("fiscal_id") val fiscalId: String,
    val password: String,
    @SerialName("captcha_input_value") val captchaInputValue: String = "-",
    @SerialName("captcha_key") val captchaKey: String = "-",
    val language: String = "fa",
    @SerialName("app_version") val appVersion: String = "44",
    @SerialName("channel_type") val channelType: String = "pwa",
)

@Serializable
data class FetchSubscriptionsRequestBody(
    @SerialName("subscriber_id") val subscriberId: String,
)

@Serializable
data class RefreshTokenRequestBody(
    val refresh: String,
    @SerialName("channel_type") val channelType: String = "pwa",
    @SerialName("fiscal_id") val fiscalId: String? = null,
)
