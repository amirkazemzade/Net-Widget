package me.amirkazemzade.netwidget.ui.login.loginpassword

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.shape
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.PreviewLightDark
import me.amirkazemzade.netwidget.R
import me.amirkazemzade.netwidget.domain.models.CaptchaBase64
import me.amirkazemzade.netwidget.domain.models.Status
import me.amirkazemzade.netwidget.ui.login.components.FieldButton
import me.amirkazemzade.netwidget.ui.login.components.FieldColumn
import me.amirkazemzade.netwidget.ui.login.loginrequest.CaptchaRow
import me.amirkazemzade.netwidget.ui.theme.NetWidgetDimensions
import me.amirkazemzade.netwidget.ui.theme.PreviewTheme

@Composable
fun LoginPasswordView(
    username: String,
    onLogin: (password: String, captchaResult: String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isCaptchaRequired: Boolean = false,
    captchaState: Status<CaptchaBase64> = Status.Idle,
    onFetchCaptcha: () -> Unit = {},
) {

    val state = rememberSaveable(saver = LoginPasswordStateSaver) { LoginPasswordState() }

    LoginPasswordView(
        state = state,
        username = username,
        onLogin = onLogin,
        modifier = modifier,
        isLoading = isLoading,
        isCaptchaRequired = isCaptchaRequired,
        captchaState = captchaState,
        onFetchCaptcha = onFetchCaptcha,
    )
}

@Composable
fun LoginPasswordView(
    state: LoginPasswordState,
    username: String,
    onLogin: (password: String, captchaResult: String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isCaptchaRequired: Boolean = false,
    captchaState: Status<CaptchaBase64> = Status.Idle,
    onFetchCaptcha: () -> Unit = {},
) {
    val passwordRequiredMessage = stringResource(R.string.password_required)
    val captchaRequiredMessage = stringResource(R.string.enter_captcha)
    val shape = MaterialTheme.shapes.large

    FieldColumn(modifier = modifier) {
        OutlinedTextField(
            value = username,
            label = { Text(stringResource(R.string.username)) },
            shape = shape,
            readOnly = true,
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .semantics {
                    contentType = ContentType.Username
                    this.shape = shape
                }
        )

        Box(modifier = Modifier.height(NetWidgetDimensions.medium))

        OutlinedTextField(
            value = state.password,
            label = { Text(stringResource(R.string.password)) },
            onValueChange = state::setPassword,
            shape = shape,
            visualTransformation = if (state.showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = if (isCaptchaRequired) ImeAction.Next else ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    callOnLogin(
                        state = state,
                        passwordRequiredMessage = passwordRequiredMessage,
                        captchaRequiredMessage = captchaRequiredMessage,
                        isCaptchaRequired = isCaptchaRequired,
                        onLogin = onLogin
                    )
                }
            ),
            isError = state.passwordError != null,
            supportingText = {
                if (state.passwordError != null) {
                    Text(state.passwordError!!)
                }
            },
            trailingIcon = {
                IconButton(onClick = state::reverseShowPassword) {
                    val id =
                        if (state.showPassword) R.drawable.rounded_visibility_24
                        else R.drawable.rounded_visibility_off_24
                    val contentDescription =
                        if (state.showPassword) stringResource(R.string.hide_password)
                        else stringResource(R.string.show_password)
                    Icon(painter = painterResource(id), contentDescription = contentDescription)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .semantics {
                    contentType = ContentType.Password
                    this.shape = shape
                    this.password()
                },
        )

        if (isCaptchaRequired) {
            Box(modifier = Modifier.height(NetWidgetDimensions.medium))

            CaptchaRow(
                captchaState = captchaState,
                onFetchCaptcha = onFetchCaptcha,
            )
            OutlinedTextField(
                value = state.captcha,
                label = { Text(stringResource(R.string.captcha)) },
                shape = shape,
                onValueChange = state::setCaptcha,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        callOnLogin(
                            state = state,
                            passwordRequiredMessage = passwordRequiredMessage,
                            captchaRequiredMessage = captchaRequiredMessage,
                            isCaptchaRequired = isCaptchaRequired,
                            onLogin = onLogin
                        )
                    }
                ),
                singleLine = true,
                isError = state.captchaError != null,
                supportingText = {
                    if (state.captchaError != null) {
                        Text(state.captchaError!!)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Box(modifier = Modifier.height(NetWidgetDimensions.large))

        FieldButton(
            isLoading = isLoading,
            text = stringResource(R.string.login),
            onClick = {
                callOnLogin(
                    state = state,
                    passwordRequiredMessage = passwordRequiredMessage,
                    captchaRequiredMessage = captchaRequiredMessage,
                    isCaptchaRequired = isCaptchaRequired,
                    onLogin = onLogin
                )
            },
        )
    }

}

private fun callOnLogin(
    state: LoginPasswordState,
    passwordRequiredMessage: String,
    captchaRequiredMessage: String,
    isCaptchaRequired: Boolean,
    onLogin: (String, String) -> Unit,
) {
    if (!state.validate(passwordRequiredMessage, captchaRequiredMessage, isCaptchaRequired)) return
    onLogin(state.password, if (isCaptchaRequired) state.captcha else "-")
}


@PreviewLightDark
@Composable
private fun LoginPasswordViewPreviewTheme() {
    PreviewTheme {
        LoginPasswordView(
            username = "123456789",
            onLogin = { _, _ -> }
        )
    }
}
