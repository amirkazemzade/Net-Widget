package me.amirkazemzade.netwidget.domain.usecases

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import me.amirkazemzade.netwidget.data.utils.JwtUtils
import me.amirkazemzade.netwidget.domain.exceptions.InvalidAuthenticationException
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.AuthRepository
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import javax.inject.Inject

class CheckAuthUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val authRepository: AuthRepository,
) : GeneralUseCase<Unit>(sessionRepository, "CheckAuthUseCase") {

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<RequestStatus<Unit>> = handleFlowRequest {
        sessionRepository.getSessionFlow().flatMapLatest { session ->
            if (session == null ||
                session.sid.isBlank() ||
                JwtUtils.isTokenExpiringSoon(session.refreshToken, skewSeconds = 0L)
            ) {
                flowOf(RequestStatus.Error(InvalidAuthenticationException()))
            } else if (JwtUtils.isTokenExpiringSoon(session.accessToken, skewSeconds = 60L)) {
                flow {
                    emit(RequestStatus.Loading)
                    authRepository.refreshSession(session)
                    emit(RequestStatus.Success(Unit))
                }
            } else {
                flowOf(RequestStatus.Success(Unit))
            }
        }
    }
}
