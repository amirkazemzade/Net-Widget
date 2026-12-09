package me.amirkazemzade.netwidget.ui.login.loginpassword

import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.core.os.bundleOf

class LoginPasswordState {
    private var _password by mutableStateOf("")
    val password: String
        get() = _password

    private var _showPassword by mutableStateOf(false)
    val showPassword: Boolean
        get() = _showPassword

    private var _captcha by mutableStateOf("")
    val captcha: String
        get() = _captcha

    var passwordError by mutableStateOf<String?>(null)
    var captchaError by mutableStateOf<String?>(null)

    fun validate(
        passwordRequiredMessage: String,
        captchaRequiredMessage: String = "",
        isCaptchaRequired: Boolean = false,
    ): Boolean {
        passwordError = if (password.isBlank()) passwordRequiredMessage else null
        captchaError = if (isCaptchaRequired && captcha.isBlank()) captchaRequiredMessage else null

        return passwordError == null && captchaError == null
    }

    fun reverseShowPassword() {
        _showPassword = !showPassword
    }

    fun setPassword(value: String) {
        _password = value
    }

    fun setCaptcha(value: String) {
        _captcha = value
    }
}

val LoginPasswordStateSaver = Saver<LoginPasswordState, Bundle>(
    save = { state ->
        bundleOf(
            "password" to state.password,
            "passwordError" to state.passwordError,
            "captcha" to state.captcha,
            "captchaError" to state.captchaError,
        )
    },
    restore = { bundle ->
        LoginPasswordState().apply {
            setPassword(bundle.getString("password", ""))
            passwordError = bundle.getString("passwordError")
            setCaptcha(bundle.getString("captcha", ""))
            captchaError = bundle.getString("captchaError")
        }
    }
)
