package me.amirkazemzade.netwidget.domain.repositories

import kotlinx.coroutines.flow.Flow
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.models.CaptchaChallenge
import me.amirkazemzade.netwidget.domain.models.RequestStatus

interface AuthRepository {
    suspend fun getCaptcha(language: String = "fa"): Flow<RequestStatus<CaptchaChallenge>>

    suspend fun preLogin(
        fiscalId: String,
        captchaInputValue: String = "-",
        captchaKey: String = "-",
    ): Flow<RequestStatus<Unit>>

    suspend fun login(
        fiscalId: String,
        password: String,
        captchaInputValue: String = "-",
        captchaKey: String = "-",
    ): Flow<RequestStatus<AuthSession>>

    /**
     * Refreshes the [session]'s access token (and rotates refresh token if returned).
     * Throws [me.amirkazemzade.netwidget.domain.exceptions.InvalidAuthenticationException]
     * if the refresh token is expired, revoked, or rejected (400/401/403).
     */
    suspend fun refreshSession(session: AuthSession): AuthSession
}
