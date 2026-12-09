package me.amirkazemzade.netwidget.domain.usecases

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.AuthRepository
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LoginWithPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository,
) : GeneralUseCase<AuthSession>(sessionRepository, "LoginWithPasswordUseCase") {
    operator fun invoke(
        username: String,
        password: String,
        captchaResult: String = "-",
        captchaKey: String = "-",
    ): Flow<RequestStatus<Unit>> =
        handleFlowRequest {
            authRepository.login(
                fiscalId = username,
                password = password,
                captchaInputValue = captchaResult.ifBlank { "-" },
                captchaKey = captchaKey.ifBlank { "-" },
            )
        }.onEach { status ->
            if (status is RequestStatus.Success) {
                sessionRepository.setSession(status.data)
            }
        }.map { status ->
            when (status) {
                is RequestStatus.Success -> RequestStatus.Success(Unit)
                is RequestStatus.Error -> status
                RequestStatus.Loading -> RequestStatus.Loading
            }
        }
}
