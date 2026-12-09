package me.amirkazemzade.netwidget.domain.repositories

import kotlinx.coroutines.flow.Flow
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.models.Remained
import me.amirkazemzade.netwidget.domain.models.RequestStatus

interface PackagesRepository {
    fun getRemained(session: AuthSession): Flow<RequestStatus<Remained>>
}
