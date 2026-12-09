package me.amirkazemzade.netwidget.domain.models

/**
 * Represents a two-digits captcha challenge returned by `/two-digits-captcha/create/{language}`.
 */
data class CaptchaChallenge(
    val key: String,
    val imageBase64: String,
)
