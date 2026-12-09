package me.amirkazemzade.netwidget

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import me.amirkazemzade.netwidget.data.api.AuthApi
import me.amirkazemzade.netwidget.data.api.PackagesApi
import me.amirkazemzade.netwidget.data.models.requests.FetchSubscriptionsRequestBody
import me.amirkazemzade.netwidget.data.models.requests.LoginUserRequestBody
import me.amirkazemzade.netwidget.data.models.requests.PreLoginRequestBody
import me.amirkazemzade.netwidget.data.models.requests.RefreshTokenRequestBody
import me.amirkazemzade.netwidget.data.models.responses.FetchSubscriptionsData
import me.amirkazemzade.netwidget.data.models.responses.FetchSubscriptionsResponse
import me.amirkazemzade.netwidget.data.models.responses.InternetPackagesSummary
import me.amirkazemzade.netwidget.data.models.responses.LoginUserResponse
import me.amirkazemzade.netwidget.data.models.responses.PreLoginResponse
import me.amirkazemzade.netwidget.data.models.responses.RefreshTokenResponse
import me.amirkazemzade.netwidget.data.models.responses.SubscriptionDetail
import me.amirkazemzade.netwidget.data.models.responses.SubscriptionProfileData
import me.amirkazemzade.netwidget.data.models.responses.SubscriptionProfileResponse
import me.amirkazemzade.netwidget.data.models.responses.TokenPairResponse
import me.amirkazemzade.netwidget.data.models.responses.TwoDigitsCaptchaResponse
import me.amirkazemzade.netwidget.data.repositories.AuthRepositoryImpl
import me.amirkazemzade.netwidget.data.repositories.PackagesRepositoryImpl
import me.amirkazemzade.netwidget.domain.exceptions.InvalidAuthenticationException
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.util.Base64

class AuthAndPackagesRepositoryTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun jwtWithExp(expSeconds: Long): String {
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256"}""".toByteArray())
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"exp":$expSeconds}""".toByteArray())
        return "$header.$payload.sig"
    }

    private val futureExp = (System.currentTimeMillis() / 1000L) + 3600L
    private val pastExp = (System.currentTimeMillis() / 1000L) - 3600L

    @Test
    fun `preLogin parses 400 errorBody result_code 102 and 103`() = runBlocking {
        val sessionRepo = FakeSessionRepository()
        val authApi = FakeAuthApi(
            preLoginHandler = {
                Response.error(
                    400,
                    """{"result_code":102,"message":"کپچا وارد نشده است","errors":{}}"""
                        .toResponseBody("application/json".toMediaType())
                )
            }
        )
        val repo = AuthRepositoryImpl(authApi, sessionRepo, json)

        val status = repo.preLogin("09120000000").filterNot { it is RequestStatus.Loading }.first()
        assertTrue(status is RequestStatus.Error)
        val err = status as RequestStatus.Error
        assertEquals(400, err.statusCode)
        assertEquals(102, err.resultCode)
        assertEquals("کپچا وارد نشده است", err.message)
    }

    @Test
    fun `login exchanges credentials for tokens and resolves sid`() = runBlocking {
        val sessionRepo = FakeSessionRepository()
        val access = jwtWithExp(futureExp)
        val refresh = jwtWithExp(futureExp + 86400)
        val authApi = FakeAuthApi(
            loginHandler = {
                Response.success(
                    LoginUserResponse(
                        resultCode = 0,
                        message = "عملیات موفق",
                        idCustomer = "2735696",
                        userName = "09120000000",
                        token = TokenPairResponse(access = access, refresh = refresh),
                    )
                )
            },
            subscriptionsHandler = { _, body ->
                assertEquals("2735696", body.subscriberId)
                Response.success(
                    FetchSubscriptionsResponse(
                        error = false,
                        data = FetchSubscriptionsData(
                            details = mapOf(
                                "9981188186" to SubscriptionDetail(subscriptionId = "SID123_TS456_0")
                            )
                        )
                    )
                )
            }
        )
        val repo = AuthRepositoryImpl(authApi, sessionRepo, json)

        val status = repo.login("09120000000", "secret").filterNot { it is RequestStatus.Loading }.first()
        assertTrue(status is RequestStatus.Success)
        val session = (status as RequestStatus.Success).data
        assertEquals(access, session.accessToken)
        assertEquals(refresh, session.refreshToken)
        assertEquals("SID123_TS456_0", session.sid)
        assertEquals("09120000000", session.fiscalId)
    }

    @Test
    fun `getRemained proactively refreshes expiring access token and updates session`() = runBlocking {
        val expiringAccess = jwtWithExp(pastExp)
        val freshAccess = jwtWithExp(futureExp)
        val rotatedRefresh = jwtWithExp(futureExp + 86400)
        val initialSession = AuthSession(
            accessToken = expiringAccess,
            refreshToken = jwtWithExp(futureExp + 1000),
            sid = "SID_TEST",
            fiscalId = "09120000000",
        )
        val sessionRepo = FakeSessionRepository(initialSession)
        val authApi = FakeAuthApi(
            refreshHandler = {
                Response.success(RefreshTokenResponse(access = freshAccess, refresh = rotatedRefresh))
            }
        )
        val authRepo = AuthRepositoryImpl(authApi, sessionRepo, json)
        val packagesApi = FakePackagesApi { authHeader, sid ->
            assertEquals("Bearer $freshAccess", authHeader)
            assertEquals("SID_TEST", sid)
            Response.success(
                SubscriptionProfileResponse(
                    error = false,
                    data = SubscriptionProfileData(
                        internetPackages = InternetPackagesSummary(
                            totalInternetValue = 2048.0,
                            internetPercentage = 50.0,
                        )
                    )
                )
            )
        }
        val packagesRepo = PackagesRepositoryImpl(packagesApi, authRepo)

        val status = packagesRepo.getRemained(initialSession).filterNot { it is RequestStatus.Loading }.first()
        assertTrue(status is RequestStatus.Success)
        val remained = (status as RequestStatus.Success).data
        assertEquals(2048L, remained.traffic.toMB())
        assertEquals(0.5f, remained.percentage, 0.001f)
        assertEquals(freshAccess, sessionRepo.getSession()?.accessToken)
        assertEquals(rotatedRefresh, sessionRepo.getSession()?.refreshToken)
    }

    @Test
    fun `getRemained retries once on 401 and throws InvalidAuthenticationException if still unauthorized`() = runBlocking {
        val validAccess = jwtWithExp(futureExp)
        val refreshedAccess = jwtWithExp(futureExp + 100)
        val initialSession = AuthSession(
            accessToken = validAccess,
            refreshToken = jwtWithExp(futureExp + 86400),
            sid = "SID_TEST",
        )
        val sessionRepo = FakeSessionRepository(initialSession)
        val authApi = FakeAuthApi(
            refreshHandler = {
                Response.success(RefreshTokenResponse(access = refreshedAccess, refresh = null))
            }
        )
        val authRepo = AuthRepositoryImpl(authApi, sessionRepo, json)
        var calls = 0
        val packagesApi = FakePackagesApi { _, _ ->
            calls++
            Response.error(401, "".toResponseBody(null))
        }
        val packagesRepo = PackagesRepositoryImpl(packagesApi, authRepo)

        var thrown = false
        try {
            packagesRepo.getRemained(initialSession).filterNot { it is RequestStatus.Loading }.first()
        } catch (_: InvalidAuthenticationException) {
            thrown = true
        }
        assertTrue(thrown)
        assertEquals(2, calls)
    }

    private class FakeSessionRepository(initial: AuthSession? = null) : SessionRepository {
        private val flow = MutableStateFlow(initial)
        override suspend fun getSession(): AuthSession? = flow.value
        override fun getSessionFlow(): Flow<AuthSession?> = flow
        override suspend fun setSession(session: AuthSession) { flow.value = session }
        override suspend fun updateTokens(accessToken: String, refreshToken: String?) {
            val cur = flow.value ?: return
            flow.value = cur.copy(
                accessToken = accessToken,
                refreshToken = refreshToken?.takeIf { it.isNotBlank() } ?: cur.refreshToken
            )
        }
        override suspend fun isLoggedIn(): Boolean = flow.value != null
        override fun isLoggedInFlow(): Flow<Boolean> = flow.map { it != null }
        override suspend fun clearData() { flow.value = null }
    }

    private class FakeAuthApi(
        private val preLoginHandler: suspend (PreLoginRequestBody) -> Response<PreLoginResponse> = {
            Response.success(PreLoginResponse(0, "ok"))
        },
        private val loginHandler: suspend (LoginUserRequestBody) -> Response<LoginUserResponse> = {
            Response.error(500, "".toResponseBody(null))
        },
        private val subscriptionsHandler: suspend (String, FetchSubscriptionsRequestBody) -> Response<FetchSubscriptionsResponse> = { _, _ ->
            Response.error(500, "".toResponseBody(null))
        },
        private val refreshHandler: suspend (RefreshTokenRequestBody) -> Response<RefreshTokenResponse> = {
            Response.error(401, "".toResponseBody(null))
        },
    ) : AuthApi {
        override suspend fun createCaptcha(language: String, requestedWith: String): Response<TwoDigitsCaptchaResponse> =
            Response.error(500, "".toResponseBody(null))
        override suspend fun fetchCaptchaImage(imagePathOrUrl: String): Response<ResponseBody> =
            Response.error(500, "".toResponseBody(null))
        override suspend fun preLoginUser(body: PreLoginRequestBody) = preLoginHandler(body)
        override suspend fun loginUser(body: LoginUserRequestBody) = loginHandler(body)
        override suspend fun fetchSubscriptions(authorization: String, body: FetchSubscriptionsRequestBody) =
            subscriptionsHandler(authorization, body)
        override suspend fun refreshToken(body: RefreshTokenRequestBody) = refreshHandler(body)
    }

    private class FakePackagesApi(
        private val handler: suspend (String, String) -> Response<SubscriptionProfileResponse>,
    ) : PackagesApi {
        override suspend fun getSubscriptionProfileFiltered(
            authorization: String,
            sid: String,
            selfcareMode: RequestBody,
            pack: RequestBody,
            bonus: RequestBody,
            balance: RequestBody,
        ): Response<SubscriptionProfileResponse> = handler(authorization, sid)
    }
}
