package com.ankit.rideshare.app.data

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    // Only allow unencrypted traffic to a local development server.
    fun serverUrl(input: String): String? {
        val value = input.trim()
        val url = HttpUrl.parse(if ("://" in value) value else "http://$value") ?: return null
        if (url.username().isNotEmpty() || url.password().isNotEmpty() ||
            url.query() != null || url.fragment() != null || url.encodedPath() != "/"
        ) return null
        val host = url.host()
        if (url.scheme() == "http" && host != "localhost" && host != "::1") {
            val octets = host.split('.').map { it.toIntOrNull() ?: return null }
            if (octets.size != 4 || octets.any { it !in 0..255 }) return null
            val (first, second) = octets
            if (first !in listOf(10, 127) && !(first == 192 && second == 168) &&
                !(first == 172 && second in 16..31)
            ) return null
        }
        return url.toString()
    }

    fun configuredUrl(input: String): String? = serverUrl(input)?.takeIf {
        com.ankit.rideshare.app.BuildConfig.LOCAL_DEMO || it.startsWith("https://")
    }

    fun create(tokenStore: TokenStore, serverUrl: String): ApiService {

        val authInterceptor = Interceptor { chain ->
            val path = chain.request().url().encodedPath()
            val auth = path.startsWith("/api/auth/") || path == "/api/health"
            val token = if (auth) null else runBlocking { tokenStore.token() }
            val request = if (token != null) {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(request)
        }

        val client = OkHttpClient.Builder()
            .followRedirects(false)
            .addInterceptor(authInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl(serverUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
