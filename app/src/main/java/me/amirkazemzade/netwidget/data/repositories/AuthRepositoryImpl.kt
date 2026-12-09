package me.amirkazemzade.netwidget.data.repositories

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import me.amirkazemzade.netwidget.data.api.AuthApi
import me.amirkazemzade.netwidget.data.models.requests.FetchSubscriptionsRequestBody
import me.amirkazemzade.netwidget.data.models.requests.LoginUserRequestBody
import me.amirkazemzade.netwidget.data.models.requests.PreLoginRequestBody
import me.amirkazemzade.netwidget.data.models.requests.RefreshTokenRequestBody
import me.amirkazemzade.netwidget.data.models.responses.ApiErrorResponse
import me.amirkazemzade.netwidget.data.utils.JwtUtils
import me.amirkazemzade.netwidget.domain.exceptions.AppException
import me.amirkazemzade.netwidget.domain.exceptions.InvalidAuthenticationException
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.models.CaptchaChallenge
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.AuthRepository
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import retrofit2.Response
import javax.inject.Inject
import kotlin.io.encoding.Base64

class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val sessionRepository: SessionRepository,
    private val json: Json,
) : AuthRepository {

    private val refreshMutex = Mutex()

    override suspend fun getCaptcha(language: String): Flow<RequestStatus<CaptchaChallenge>> = flow {
        emit(RequestStatus.Loading)
        val createResponse = authApi.createCaptcha(language = language)
        if (!createResponse.isSuccessful) {
            emit(RequestStatus.Error(createResponse.message(), createResponse.code()))
            return@flow
        }

        val challenge = createResponse.body()
        if (challenge == null || challenge.key.isBlank() || challenge.imageUrl.isBlank()) {
            emit(RequestStatus.Error("Invalid captcha response"))
            return@flow
        }

        val imagePath = challenge.imageUrl.trimStart('/')
        val imageResponse = authApi.fetchCaptchaImage(imagePath)
        if (!imageResponse.isSuccessful) {
            emit(RequestStatus.Error(imageResponse.message(), imageResponse.code()))
            return@flow
        }

        val imageBytes = imageResponse.body()?.bytes()
        if (imageBytes == null || imageBytes.isEmpty()) {
            emit(RequestStatus.Error("Empty captcha image"))
            return@flow
        }

        emit(
            RequestStatus.Success(
                CaptchaChallenge(
                    key = challenge.key,
                    imageBase64 = Base64.encode(imageBytes),
                )
            )
        )
    }

    override suspend fun preLogin(
        fiscalId: String,
        captchaInputValue: String,
        captchaKey: String,
    ): Flow<RequestStatus<Unit>> = flow {
        emit(RequestStatus.Loading)
        val response = authApi.preLoginUser(
            PreLoginRequestBody(
                fiscalId = fiscalId.trim(),
                captchaInputValue = captchaInputValue.ifBlank { "-" },
                captchaKey = captchaKey.ifBlank { "-" },
            )
        )

        if (response.isSuccessful) {
            val body = response.body()
            if (body != null && body.resultCode == 0) {
                emit(RequestStatus.Success(Unit))
            } else {
                emit(
                    RequestStatus.Error(
                        message = body?.message?.ifBlank { null } ?: "Pre-login failed",
                        statusCode = response.code(),
                        resultCode = body?.resultCode,
                    )
                )
            }
        } else {
            emit(parseErrorResponse(response))
        }
    }

    override suspend fun login(
        fiscalId: String,
        password: String,
        captchaInputValue: String,
        captchaKey: String,
    ): Flow<RequestStatus<AuthSession>> = flow {
        emit(RequestStatus.Loading)
        val trimmedFiscalId = fiscalId.trim()
        val loginResponse = authApi.loginUser(
            LoginUserRequestBody(
                fiscalId = trimmedFiscalId,
                password = password,
                captchaInputValue = captchaInputValue.ifBlank { "-" },
                captchaKey = captchaKey.ifBlank { "-" },
            )
        )

        if (!loginResponse.isSuccessful) {
            emit(parseErrorResponse(loginResponse))
            return@flow
        }

        val loginBody = loginResponse.body()
        if (loginBody == null || loginBody.resultCode != 0) {
            emit(
                RequestStatus.Error(
                    message = loginBody?.message?.ifBlank { null } ?: "Login failed",
                    statusCode = loginResponse.code(),
                    resultCode = loginBody?.resultCode,
                )
            )
            return@flow
        }

        val tokens = loginBody.token
        val idCustomer = loginBody.idCustomer
        if (tokens == null || tokens.access.isBlank() || tokens.refresh.isBlank() || idCustomer.isNullOrBlank()) {
            emit(RequestStatus.Error("Incomplete login response from server"))
            return@flow
        }

        val subsResponse = authApi.fetchSubscriptions(
            authorization = "Bearer ${tokens.access}",
            body = FetchSubscriptionsRequestBody(subscriberId = idCustomer),
        )
        if (!subsResponse.isSuccessful) {
            emit(parseErrorResponse(subsResponse))
            return@flow
        }

        val subsBody = subsResponse.body()
        val sid = subsBody?.data?.details?.values?.firstOrNull()?.subscriptionId
        if (subsBody == null || subsBody.error || sid.isNullOrBlank()) {
            emit(RequestStatus.Error("No active subscription found"))
            return@flow
        }

        emit(
            RequestStatus.Success(
                AuthSession(
                    accessToken = tokens.access,
                    refreshToken = tokens.refresh,
                    sid = sid,
                    fiscalId = trimmedFiscalId,
                    channelType = "pwa",
                )
            )
        )
    }

    override suspend fun refreshSession(session: AuthSession): AuthSession = refreshMutex.withLock {
        // If another coroutine already refreshed the token while we were waiting on the lock, reuse it.
        val latest = sessionRepository.getSession()
        if (latest != null &&
            latest.accessToken != session.accessToken &&
            !JwtUtils.isTokenExpiringSoon(latest.accessToken, skewSeconds = 60L)
        ) {
            return latest
        }

        if (JwtUtils.isTokenExpiringSoon(session.refreshToken, skewSeconds = 0L)) {
            throw InvalidAuthenticationException()
        }

        val response = authApi.refreshToken(
            RefreshTokenRequestBody(
                refresh = session.refreshToken,
                channelType = session.channelType,
                fiscalId = session.fiscalId?.takeIf { it.isNotBlank() },
            )
        )

        if (response.code() in listOf(400, 401, 403)) {
            throw InvalidAuthenticationException()
        }
        if (!response.isSuccessful) {
            throw AppException("Token refresh failed (${response.code()})")
        }

        val body = response.body()
        val newAccess = body?.access
        if (newAccess.isNullOrBlank()) {
            throw AppException("Invalid token refresh response")
        }

        val rotatedRefresh = body.refresh?.takeIf { it.isNotBlank() } ?: session.refreshToken
        val updated = session.copy(
            accessToken = newAccess,
            refreshToken = rotatedRefresh,
        )
        sessionRepository.setSession(updated)
        return updated
    }

    private fun <T> parseErrorResponse(response: Response<T>): RequestStatus.Error {
        val raw = response.errorBody()?.string()
        val parsed = raw?.let {
            runCatching { json.decodeFromString<ApiErrorResponse>(it) }.getOrNull()
        }
        val message = parsed?.message?.takeIf { it.isNotBlank() }
            ?: response.message().takeIf { it.isNotBlank() }
            ?: "Request failed (${response.code()})"
        return RequestStatus.Error(
            message = message,
            statusCode = response.code(),
            resultCode = parsed?.resultCode,
        )
    }
}
