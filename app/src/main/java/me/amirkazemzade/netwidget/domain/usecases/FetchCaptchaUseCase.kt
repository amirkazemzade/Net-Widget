package me.amirkazemzade.netwidget.domain.usecases

import kotlinx.coroutines.flow.Flow
import me.amirkazemzade.netwidget.domain.models.CaptchaChallenge
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.AuthRepository
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "FetchCaptchaUseCase"

@Singleton
class FetchCaptchaUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    sessionRepository: SessionRepository,
) : GeneralUseCase<CaptchaChallenge>(sessionRepository, TAG) {

    operator fun invoke(language: String = "fa"): Flow<RequestStatus<CaptchaChallenge>> =
        handleFlowRequest { authRepository.getCaptcha(language = language) }
}
