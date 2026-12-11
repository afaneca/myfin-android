package com.afaneca.myfin.di

import android.content.Context
import com.afaneca.myfin.R
import com.afaneca.myfin.data.model.SaveAnnualPlanMoveJsonAdapter
import com.afaneca.myfin.data.network.MyFinApiServices
import com.afaneca.myfin.BuildConfig
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.data.source.TransientDataSource
import com.afaneca.myfin.data.network.ApiSession
import java.io.IOException
import okhttp3.HttpUrl
import com.afaneca.myfin.domain.repository.SettingsGateway
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .add(SaveAnnualPlanMoveJsonAdapter)
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        settingsGateway: SettingsGateway,
        authHeaderInterceptor: AuthHeaderInterceptor,
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                // Dynamically set the base url for api calls based on saved user preferences
                var request = chain.request()

                // Get the base URL from settings repository
                val baseUrlResult = runBlocking { settingsGateway.getBaseApiUrl() }
                val parsedUrl = (baseUrlResult as? Result.Success)?.data
                    ?: throw IOException("API instance is unavailable")
                val loginOrigin = request.tag(HttpUrl::class.java)
                if (loginOrigin != null && loginOrigin != parsedUrl) {
                    throw IOException("API instance changed before login")
                }
                val newUrl = request.url.newBuilder()
                    .scheme(parsedUrl.scheme)
                    .host(parsedUrl.host)
                    .port(parsedUrl.port)
                    .build()
                request = request.newBuilder().url(newUrl).build()

                chain.proceed(request)
            }
            .addInterceptor(authHeaderInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        @ApplicationContext context: Context,
        okHttpClient: OkHttpClient,
        moshi: Moshi,
        transientDataSource: TransientDataSource,
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(context.getString(R.string.default_api_base_url))
            .callFactory { request ->
                val session = ApiSession.current.get()
                    ?: ApiSession(transientDataSource.sessionVersion, transientDataSource.getSessionData())
                okHttpClient.newCall(request.newBuilder().tag(ApiSession::class.java, session).build())
            }
            .addConverterFactory(MoshiConverterFactory.create(moshi)).build()
    }

    private fun getAppVersion(): String = BuildConfig.VERSION_NAME

    @Provides
    @Singleton
    fun provideMyFinApiServices(retrofit: Retrofit): MyFinApiServices {
        return retrofit.create(MyFinApiServices::class.java)
    }
}

class AuthHeaderInterceptor @Inject constructor(
    private val transientDataSource: TransientDataSource,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val snapshot = original.tag(ApiSession::class.java)
            ?: throw IOException("Missing API session")
        if (snapshot.version != transientDataSource.sessionVersion) {
            throw IOException("Session changed before request")
        }
        val isLogin = original.tag(HttpUrl::class.java) != null
        val session = snapshot.credentials
        val origin = session?.baseApiUrl?.toHttpUrlOrNull()
        if (!isLogin && (origin == null || original.url.scheme != origin.scheme ||
                original.url.host != origin.host || original.url.port != origin.port)) {
            throw IOException("Session does not belong to this API instance")
        }
        val request = original.newBuilder()
            .header("X-App-Version", BuildConfig.VERSION_NAME)
            .header("X-Platform", "Android")
            .removeHeader("authusername")
            .removeHeader("sessionkey")
            .header("mobile", "true")
            .apply {
                if (!isLogin && session != null) {
                    header("authusername", session.username)
                    header("sessionkey", session.sessionKey)
                }
            }
            .build()

        return chain.proceed(request)
    }
}
