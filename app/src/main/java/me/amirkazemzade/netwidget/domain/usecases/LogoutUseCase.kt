package me.amirkazemzade.netwidget.domain.usecases

import kotlinx.coroutines.flow.Flow
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
) : GeneralUseCase<Unit>(sessionRepository, "LogoutUseCase") {
    operator fun invoke(): Flow<RequestStatus<Unit>> = handleRequest {
        sessionRepository.clearData()
    }
}
