package me.amirkazemzade.netwidget.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.amirkazemzade.netwidget.domain.models.CaptchaBase64
import me.amirkazemzade.netwidget.domain.models.LoginRequest
import me.amirkazemzade.netwidget.domain.models.RequestStatus
import me.amirkazemzade.netwidget.domain.models.Status
import me.amirkazemzade.netwidget.domain.usecases.FetchCaptchaUseCase
import me.amirkazemzade.netwidget.domain.usecases.LoginWithPasswordUseCase
import me.amirkazemzade.netwidget.domain.usecases.RequestLoginUseCase
import me.amirkazemzade.netwidget.ui.login.loginrequest.LoginEvent
import javax.inject.Inject

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModel @Inject constructor(
    private val fetchCaptchaUseCase: FetchCaptchaUseCase,
    private val requestLoginUseCase: RequestLoginUseCase,
    private val loginWithPasswordUseCase: LoginWithPasswordUseCase,
) : ViewModel() {

    private val _event = MutableSharedFlow<LoginEvent>()
    val event = _event.asSharedFlow()

    private val _isCaptchaRequired = MutableStateFlow(false)
    val isCaptchaRequired = _isCaptchaRequired.asStateFlow()

    private var currentCaptchaKey: String = "-"

    private val _fetchCaptcha = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val captchaState = _fetchCaptcha
        .flatMapLatest {
            fetchCaptchaUseCase()
        }
        .onEach { status ->
            if (status is RequestStatus.Success) {
                currentCaptchaKey = status.data.key
            }
        }
        .map { status ->
            when (status) {
                is RequestStatus.Success -> RequestStatus.Success(CaptchaBase64(status.data.imageBase64))
                is RequestStatus.Error -> status
                RequestStatus.Loading -> RequestStatus.Loading
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Status.Idle)

    private val _loginRequestState =
        MutableStateFlow<Status<LoginRequest>>(Status.Idle)
    val loginRequestState = _loginRequestState.asStateFlow()

    private val _loginWithPasswordState =
        MutableStateFlow<Status<Unit>>(Status.Idle)
    val loginWithPasswordState = _loginWithPasswordState.asStateFlow()

    fun fetchCaptcha() {
        viewModelScope.launch {
            _fetchCaptcha.emit(Unit)
        }
    }

    fun loginRequest(username: String, captchaResult: String) {
        val trimmedUsername = username.trim()
        if (trimmedUsername.isBlank()) return
        if (_isCaptchaRequired.value && captchaResult.isBlank()) return

        val captchaKey = if (_isCaptchaRequired.value) currentCaptchaKey else "-"
        val captchaInput = if (_isCaptchaRequired.value) captchaResult.trim() else "-"

        viewModelScope.launch {
            requestLoginUseCase(
                loginRequest = LoginRequest(
                    username = trimmedUsername,
                    captchaResult = captchaInput,
                ),
                captchaKey = captchaKey,
            ).collectLatest { newStatus ->
                _loginRequestState.value = newStatus

                when (newStatus) {
                    is RequestStatus.Error -> {
                        if (newStatus.resultCode == 102) {
                            _isCaptchaRequired.value = true
                            fetchCaptcha()
                        }
                        _event.emit(LoginEvent.Error(newStatus.message))
                    }

                    is RequestStatus.Success -> {
                        _isCaptchaRequired.value = false
                        currentCaptchaKey = "-"
                        _event.emit(LoginEvent.LoginRequestSuccess)
                    }

                    RequestStatus.Loading -> {}
                }
            }
        }
    }

    fun loginWithPassword(password: String, captchaResult: String = "-") {
        val currentLoginRequestState = loginRequestState.value
        if (currentLoginRequestState !is RequestStatus.Success<LoginRequest>) return
        if (password.isBlank()) return
        if (_isCaptchaRequired.value && captchaResult.isBlank()) return

        val captchaKey = if (_isCaptchaRequired.value) currentCaptchaKey else "-"
        val captchaInput = if (_isCaptchaRequired.value) captchaResult.trim() else "-"

        viewModelScope.launch {
            loginWithPasswordUseCase(
                username = currentLoginRequestState.data.username,
                password = password,
                captchaResult = captchaInput,
                captchaKey = captchaKey,
            ).collectLatest { newStatus ->
                _loginWithPasswordState.value = newStatus

                when (newStatus) {
                    is RequestStatus.Error -> {
                        if (newStatus.resultCode == 102 || newStatus.resultCode == 103) {
                            _isCaptchaRequired.value = true
                            fetchCaptcha()
                        }
                        _event.emit(LoginEvent.Error(newStatus.message))
                    }

                    is RequestStatus.Success -> {
                        _event.emit(LoginEvent.LoginPasswordSuccess)
                    }

                    RequestStatus.Loading -> {}
                }
            }
        }
    }
}
