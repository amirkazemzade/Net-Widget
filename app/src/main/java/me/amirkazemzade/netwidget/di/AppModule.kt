package me.amirkazemzade.netwidget.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import me.amirkazemzade.netwidget.BuildConfig
import me.amirkazemzade.netwidget.data.api.AuthApi
import me.amirkazemzade.netwidget.data.api.PackagesApi
import me.amirkazemzade.netwidget.data.interceptors.ShatelHeadersInterceptor
import me.amirkazemzade.netwidget.data.repositories.AuthRepositoryImpl
import me.amirkazemzade.netwidget.data.repositories.PackagesRepositoryImpl
import me.amirkazemzade.netwidget.data.repositories.SessionRepositoryImpl
import me.amirkazemzade.netwidget.domain.repositories.AuthRepository
import me.amirkazemzade.netwidget.domain.repositories.PackagesRepository
import me.amirkazemzade.netwidget.domain.repositories.SessionRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

private const val USER_PREFERENCES = "my_shatel_mobile_widget_prefs"

@Module
@InstallIn(SingletonComponent::class)
class AppModule {

    @Singleton
    @Provides
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile(USER_PREFERENCES)
        }
    }

    @Provides
    @Singleton
    fun provideOkhttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level =
                if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                else HttpLoggingInterceptor.Level.BASIC
        }

        return OkHttpClient.Builder()
            .addInterceptor(ShatelHeadersInterceptor())
            .addInterceptor(loggingInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }


    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        return Retrofit
            .Builder()
            .client(okHttpClient)
            .addConverterFactory(
                json
                    .asConverterFactory(
                        "application/json; charset=UTF8".toMediaType()
                    )
            )
            .baseUrl("https://app.shatelmobile.ir/")
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun providePackageApi(retrofit: Retrofit): PackagesApi =
        retrofit.create(PackagesApi::class.java)

    @Provides
    @Singleton
    fun provideAuthRepository(
        authApi: AuthApi,
        sessionRepository: SessionRepository,
        json: Json,
    ): AuthRepository = AuthRepositoryImpl(authApi, sessionRepository, json)

    @Provides
    @Singleton
    fun providePackagesRepository(
        packagesApi: PackagesApi,
        authRepository: AuthRepository,
    ): PackagesRepository =
        PackagesRepositoryImpl(packagesApi, authRepository)

    @Provides
    @Singleton
    fun provideSessionRepository(dataStore: DataStore<Preferences>): SessionRepository =
        SessionRepositoryImpl(dataStore)
}
