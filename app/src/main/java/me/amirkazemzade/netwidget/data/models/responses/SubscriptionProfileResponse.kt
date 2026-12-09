package me.amirkazemzade.netwidget.data.models.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SubscriptionProfileResponse(
    val error: Boolean = false,
    val data: SubscriptionProfileData? = null,
)

@Serializable
data class SubscriptionProfileData(
    val credit: Double? = null,
    @SerialName("internet_packages") val internetPackages: InternetPackagesSummary? = null,
    @SerialName("all_internet_packages") val allInternetPackages: List<InternetPackageItem> = emptyList(),
)

@Serializable
data class InternetPackagesSummary(
    @SerialName("total_internet_value") val totalInternetValue: Double? = null,
    @SerialName("internet_value") val internetValue: Double? = null,
    @SerialName("whole_internet_value") val wholeInternetValue: Double? = null,
    @SerialName("internet_percentage") val internetPercentage: Double? = null,
    @SerialName("has_unlimited_pack") val hasUnlimitedPack: Boolean = false,
    val child: List<InternetPackageItem> = emptyList(),
)

@Serializable
data class InternetPackageItem(
    val name: String? = null,
    val expire: String? = null,
    @SerialName("persian_expire_time") val persianExpireTime: String? = null,
    @SerialName("expire_time") val expireTime: String? = null,
    val remained: String? = null,
    @SerialName("remained_percentage") val remainedPercentage: Double? = null,
    @SerialName("is_unlimited") val isUnlimited: Boolean = false,
)
