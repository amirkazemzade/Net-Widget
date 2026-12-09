package me.amirkazemzade.netwidget.data.api

import me.amirkazemzade.netwidget.data.models.responses.SubscriptionProfileResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface PackagesApi {
    @Multipart
    @POST("getSubscriptionProfileFiltered/{sid}/")
    suspend fun getSubscriptionProfileFiltered(
        @Header("Authorization") authorization: String,
        @Path("sid") sid: String,
        @Part("selfcareMode") selfcareMode: RequestBody = TRUE_PART,
        @Part("pack") pack: RequestBody = TRUE_PART,
        @Part("bonus") bonus: RequestBody = TRUE_PART,
        @Part("balance") balance: RequestBody = TRUE_PART,
    ): Response<SubscriptionProfileResponse>

    companion object {
        private val TRUE_PART: RequestBody = "true".toRequestBody("text/plain".toMediaType())
    }
}
