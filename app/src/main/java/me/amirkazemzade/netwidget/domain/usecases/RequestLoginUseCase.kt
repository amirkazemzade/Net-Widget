package me.amirkazemzade.netwidget.domain.usecases

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.amirkazemzade.netwidget.domain.models.LoginRequest
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.AuthRepository
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RequestLoginUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    sessionRepository: SessionRepository,
) : GeneralUseCase<Unit>(sessionRepository, "RequestLoginUseCase") {
    operator fun invoke(
        loginRequest: LoginRequest,
        captchaKey: String = "-",
    ): Flow<RequestStatus<LoginRequest>> =
        handleFlowRequest {
            authRepository.preLogin(
                fiscalId = loginRequest.username,
                captchaInputValue = loginRequest.captchaResult.ifBlank { "-" },
                captchaKey = captchaKey.ifBlank { "-" },
            )
        }.map { status ->
            when (status) {
                is RequestStatus.Success -> RequestStatus.Success(loginRequest)
                is RequestStatus.Error -> status
                RequestStatus.Loading -> RequestStatus.Loading
            }
        }
}
