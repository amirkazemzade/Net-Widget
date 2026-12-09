package me.amirkazemzade.netwidget.data.repositories

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository

class SessionRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : SessionRepository {

    companion object {
        private val KEY_SESSION = stringPreferencesKey("auth_session")
        private val KEY_LEGACY_COOKIE = stringPreferencesKey("cookie")
        private val KEY_LEGACY_LOGIN_STATE = booleanPreferencesKey("loginState")
    }

    override suspend fun getSession(): AuthSession? {
        return dataStore.data.first()[KEY_SESSION]?.decodeSession()
    }

    override fun getSessionFlow(): Flow<AuthSession?> {
        return dataStore.data.map { preferences ->
            preferences[KEY_SESSION]?.decodeSession()
        }
    }

    override suspend fun setSession(session: AuthSession) {
        dataStore.edit {
            it[KEY_SESSION] = session.encodeSession()
            it.remove(KEY_LEGACY_COOKIE)
            it.remove(KEY_LEGACY_LOGIN_STATE)
        }
    }

    override suspend fun updateTokens(accessToken: String, refreshToken: String?) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_SESSION]?.decodeSession() ?: return@edit
            val updated = current.copy(
                accessToken = accessToken,
                refreshToken = refreshToken?.takeIf { it.isNotBlank() } ?: current.refreshToken,
            )
            prefs[KEY_SESSION] = updated.encodeSession()
        }
    }

    override suspend fun isLoggedIn(): Boolean {
        val session = getSession() ?: return false
        return session.refreshToken.isNotBlank() && session.sid.isNotBlank()
    }

    override fun isLoggedInFlow(): Flow<Boolean> {
        return getSessionFlow().map { session ->
            session != null && session.refreshToken.isNotBlank() && session.sid.isNotBlank()
        }
    }

    override suspend fun clearData() {
        dataStore.edit {
            it.remove(KEY_SESSION)
            it.remove(KEY_LEGACY_COOKIE)
            it.remove(KEY_LEGACY_LOGIN_STATE)
        }
    }

    private fun String.decodeSession(): AuthSession? =
        runCatching { Json.decodeFromString<AuthSession>(this) }.getOrNull()

    private fun AuthSession.encodeSession(): String = Json.encodeToString(this)
}
