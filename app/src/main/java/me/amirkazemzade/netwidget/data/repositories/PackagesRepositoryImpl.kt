package me.amirkazemzade.netwidget.data.repositories

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import me.amirkazemzade.netwidget.data.api.PackagesApi
import me.amirkazemzade.netwidget.data.converters.toRemained
import me.amirkazemzade.netwidget.data.utils.JwtUtils
import me.amirkazemzade.netwidget.domain.exceptions.InvalidAuthenticationException
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.models.Remained
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.AuthRepository
import me.amirkazemzade.netwidget.domain.repositories.PackagesRepository
import kotlin.math.roundToLong

class PackagesRepositoryImpl(
    private val packagesApi: PackagesApi,
    private val authRepository: AuthRepository,
) : PackagesRepository {

    override fun getRemained(session: AuthSession): Flow<RequestStatus<Remained>> = flow {
        emit(RequestStatus.Loading)

        var activeSession = if (JwtUtils.isTokenExpiringSoon(session.accessToken, skewSeconds = 60L)) {
            authRepository.refreshSession(session)
        } else {
            session
        }

        var response = packagesApi.getSubscriptionProfileFiltered(
            authorization = "Bearer ${activeSession.accessToken}",
            sid = activeSession.sid,
        )

        if (response.code() == 401) {
            activeSession = authRepository.refreshSession(activeSession)
            response = packagesApi.getSubscriptionProfileFiltered(
                authorization = "Bearer ${activeSession.accessToken}",
                sid = activeSession.sid,
            )
        }

        if (response.code() == 401 || response.code() == 403) {
            throw InvalidAuthenticationException()
        }

        if (!response.isSuccessful) {
            emit(RequestStatus.Error(response.message().ifBlank { "HTTP ${response.code()}" }, response.code()))
            return@flow
        }

        val body = response.body()
        if (body == null || body.error || body.data?.internetPackages == null) {
            emit(RequestStatus.Error("Invalid subscription profile response"))
            return@flow
        }

        emit(RequestStatus.Success(body.toRemained()))
    }
}
