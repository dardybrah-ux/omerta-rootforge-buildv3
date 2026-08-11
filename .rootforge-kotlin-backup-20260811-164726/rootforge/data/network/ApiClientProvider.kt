package com.omerta.rootforge.data.network

import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds a real Retrofit/OkHttp client against whatever backend the person configured
 * in Settings > Backend Connection — every request carries the real bearer token,
 * nothing is hardcoded or mocked.
 */
@Singleton
class ApiClientProvider @Inject constructor(private val prefs: BackendPreferences) {

    private var cachedBaseUrl: String? = null
    private var cachedApi: RootforgeApi? = null

    suspend fun get(): RootforgeApi {
        val baseUrl = prefs.baseUrl.first()
        val token = prefs.apiToken.first()
        val cached = cachedApi
        if (cached != null && cachedBaseUrl == baseUrl) return cached

        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS) // firmware uploads can be large
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .also { b: Request.Builder -> if (token.isNotBlank()) b.addHeader("Authorization", "Bearer $token") }
                    .build()
                chain.proceed(req)
            }
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(RootforgeApi::class.java)
        cachedBaseUrl = baseUrl
        cachedApi = api
        return api
    }

    suspend fun currentBaseUrl(): String = prefs.baseUrl.first()
    suspend fun currentToken(): String = prefs.apiToken.first()
}
