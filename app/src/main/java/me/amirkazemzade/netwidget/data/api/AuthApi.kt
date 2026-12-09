package me.amirkazemzade.netwidget.data.api

import me.amirkazemzade.netwidget.data.models.requests.FetchSubscriptionsRequestBody
import me.amirkazemzade.netwidget.data.models.requests.LoginUserRequestBody
import me.amirkazemzade.netwidget.data.models.requests.PreLoginRequestBody
import me.amirkazemzade.netwidget.data.models.requests.RefreshTokenRequestBody
import me.amirkazemzade.netwidget.data.models.responses.FetchSubscriptionsResponse
import me.amirkazemzade.netwidget.data.models.responses.LoginUserResponse
import me.amirkazemzade.netwidget.data.models.responses.PreLoginResponse
import me.amirkazemzade.netwidget.data.models.responses.RefreshTokenResponse
import me.amirkazemzade.netwidget.data.models.responses.TwoDigitsCaptchaResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Url

interface AuthApi {

    @GET("two-digits-captcha/create/{language}")
    suspend fun createCaptcha(
        @Path("language") language: String = "fa",
        @Header("X-Requested-With") requestedWith: String = "XMLHttpRequest",
    ): Response<TwoDigitsCaptchaResponse>

    @GET
    suspend fun fetchCaptchaImage(
        @Url imagePathOrUrl: String,
    ): Response<ResponseBody>

    @POST("pre-login-user/")
    suspend fun preLoginUser(
        @Body body: PreLoginRequestBody,
    ): Response<PreLoginResponse>

    @POST("login-user/")
    suspend fun loginUser(
        @Body body: LoginUserRequestBody,
    ): Response<LoginUserResponse>

    @POST("fetch_subscriptions/")
    suspend fun fetchSubscriptions(
        @Header("Authorization") authorization: String,
        @Body body: FetchSubscriptionsRequestBody,
    ): Response<FetchSubscriptionsResponse>

    @POST("api/token/refresh/")
    suspend fun refreshToken(
        @Body body: RefreshTokenRequestBody,
    ): Response<RefreshTokenResponse>
}
