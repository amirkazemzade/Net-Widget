package me.amirkazemzade.netwidget.domain.repositories

import kotlinx.coroutines.flow.Flow
import me.amirkazemzade.netwidget.domain.models.AuthSession

interface SessionRepository {
    suspend fun getSession(): AuthSession?
    fun getSessionFlow(): Flow<AuthSession?>
    suspend fun setSession(session: AuthSession)
    suspend fun updateTokens(accessToken: String, refreshToken: String? = null)
    suspend fun isLoggedIn(): Boolean
    fun isLoggedInFlow(): Flow<Boolean>
    suspend fun clearData()
}
