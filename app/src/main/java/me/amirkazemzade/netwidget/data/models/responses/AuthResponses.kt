package me.amirkazemzade.netwidget.data.models.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorResponse(
    @SerialName("result_code") val resultCode: Int? = null,
    val message: String? = null,
)

@Serializable
data class PreLoginResponse(
    @SerialName("result_code") val resultCode: Int,
    val message: String = "",
)

@Serializable
data class LoginUserResponse(
    @SerialName("result_code") val resultCode: Int,
    val message: String = "",
    @SerialName("id_customer") val idCustomer: String? = null,
    @SerialName("user_name") val userName: String? = null,
    val token: TokenPairResponse? = null,
)

@Serializable
data class TokenPairResponse(
    val access: String,
    val refresh: String,
)

@Serializable
data class FetchSubscriptionsResponse(
    val error: Boolean = false,
    val data: FetchSubscriptionsData? = null,
)

@Serializable
data class FetchSubscriptionsData(
    val details: Map<String, SubscriptionDetail> = emptyMap(),
)

@Serializable
data class SubscriptionDetail(
    @SerialName("subscription_id") val subscriptionId: String,
    @SerialName("icc_id") val iccId: String? = null,
)

@Serializable
data class RefreshTokenResponse(
    val access: String? = null,
    val refresh: String? = null,
)

@Serializable
data class TwoDigitsCaptchaResponse(
    val key: String,
    @SerialName("image_url") val imageUrl: String,
    @SerialName("audio_url") val audioUrl: String? = null,
)
