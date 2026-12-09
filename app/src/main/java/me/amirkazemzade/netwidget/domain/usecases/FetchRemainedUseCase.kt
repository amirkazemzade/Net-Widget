package me.amirkazemzade.netwidget.domain.usecases

import kotlinx.coroutines.flow.Flow
import me.amirkazemzade.netwidget.domain.models.Remained
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.repositories.PackagesRepository
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FetchRemainedUseCase @Inject constructor(
    sessionRepository: SessionRepository,
    private val packagesRepository: PackagesRepository,
) : GeneralUseCase<Remained>(sessionRepository, "FetchRemainedUseCase") {

    operator fun invoke(): Flow<RequestStatus<Remained>> = handleAuthenticatedRequestWithSession { session ->
        packagesRepository.getRemained(session)
    }
}
