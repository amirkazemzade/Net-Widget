package me.amirkazemzade.netwidget.data.interceptors

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches the required headers for the ShatelMobile PWA backend (`https://app.shatelmobile.ir/`).
 */
class ShatelHeadersInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val request = original.newBuilder()
            .header("Accept", "application/json, text/plain, */*")
            .header("Origin", "https://my.shatelmobile.ir")
            .header("Referer", "https://my.shatelmobile.ir/")
            .build()
        return chain.proceed(request)
    }
}
