package me.amirkazemzade.netwidget.domain.usecases

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import me.amirkazemzade.netwidget.domain.exceptions.AppException
import me.amirkazemzade.netwidget.domain.exceptions.InvalidAuthenticationException
import me.amirkazemzade.netwidget.domain.models.AuthSession
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.models.RequestStatus.Error
import me.amirkazemzade.netwidget.domain.models.RequestStatus.Loading
import me.amirkazemzade.netwidget.domain.models.RequestStatus.Success
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository

abstract class GeneralUseCase<T>(
    private val sessionRepository: SessionRepository,
    private val tag: String,
) {
    fun handleAuthenticatedRequestWithSession(
        request: suspend (session: AuthSession) -> Flow<RequestStatus<T>>,
    ): Flow<RequestStatus<T>> =
        handleFlowRequest {
            val session = sessionRepository.getSession() ?: throw InvalidAuthenticationException()
            request(session)
        }

    fun handleFlowRequest(
        request: suspend () -> Flow<RequestStatus<T>>,
    ): Flow<RequestStatus<T>> =
        flow {
            request()
                .onEach { result ->
                    when (result) {
                        is Success -> emit(result)
                        is Error -> emit(result)
                        Loading -> emit(Loading)
                    }
                }
                .collect()
        }.handleExceptions()

    fun handleRequest(
        request: suspend () -> T,
    ): Flow<RequestStatus<T>> =
        flow {
            emit(Loading)
            val result = request()
            emit(Success(result))
        }.handleExceptions()

    private fun <R> Flow<RequestStatus<R>>.handleExceptions(): Flow<RequestStatus<R>> =
        catch { exception ->
            if (exception is AppException) {
                if (exception is InvalidAuthenticationException) {
                    sessionRepository.clearData()
                }
                emit(Error(exception.errorMessage))
                return@catch
            }
            Log.e(tag, exception.message, exception)
            emit(Error("Something went wrong"))
        }
}
