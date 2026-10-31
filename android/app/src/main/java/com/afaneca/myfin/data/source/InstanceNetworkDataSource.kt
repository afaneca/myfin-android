package com.afaneca.myfin.data.source

import com.afaneca.myfin.data.model.InstanceInfoDto
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface InstanceNetworkDataSource {
    suspend fun checkInstance(url: String): Result<Unit, DomainError>
}

internal interface InstanceInfoService {
    @GET
    suspend fun getInfo(@Url url: String): InstanceInfoDto
}

@Singleton
class RetrofitInstanceNetworkDataSource @Inject constructor(moshi: Moshi) : InstanceNetworkDataSource {
    // A public probe must target the candidate URL, without saved-host rewriting or auth headers.
    private val service = Retrofit.Builder()
        .baseUrl("https://localhost/")
        .client(OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build())
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(InstanceInfoService::class.java)

    override suspend fun checkInstance(url: String): Result<Unit, DomainError> = try {
        val info = service.getInfo(url)
        if (info.info == "MyFin API" && info.version.isNotBlank()) Result.Success(Unit)
        else Result.Error(DomainError.InvalidFormat)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.Error(DomainError.Network)
    }
}
