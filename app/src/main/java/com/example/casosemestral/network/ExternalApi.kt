package com.example.casosemestral.network

import com.example.casosemestral.BuildConfig
import com.google.gson.annotations.SerializedName
import com.google.gson.JsonElement
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class CountryDto(
    val name: CountryNameDto,
    val capital: List<String>? = null,
    val population: Long,
    val flags: CountryFlagDto
)

data class CountryNameDto(
    val common: String
)

data class CountryFlagDto(
    @SerializedName("png") val imageUrl: String
)

interface ExternalApiService {
    @GET("region/americas")
    suspend fun getAmericanCountries(
        @Query("fields") fields: String = "name,capital,population,flags"
    ): Response<JsonElement>
}

object ExternalApiClient {
    private val client = OkHttpClient.Builder().build()

    val service: ExternalApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.COUNTRIES_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExternalApiService::class.java)
    }
}
