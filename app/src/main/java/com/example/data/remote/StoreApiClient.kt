package com.example.data.remote

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

object StoreApiClient {

    private const val USER_AGENT = "FreeGamesVaultAndroid/1.1 (Standalone Free Game Tracker)"

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun getJson(url: String): String = getText(url, "application/json")

    fun getJsonWithBearer(url: String, bearerToken: String): String {
        require(url.startsWith("https://")) { "Only HTTPS endpoints are permitted" }
        val client = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("Authorization", "Bearer $bearerToken")
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} fetching $url")
            }
            return response.body?.string() ?: throw IOException("Empty response body from $url")
        }
    }

    fun getXml(url: String): String = getText(url, "application/rss+xml, application/xml, text/xml")

    private fun getText(url: String, accept: String): String {
        require(url.startsWith("https://")) { "Only HTTPS endpoints are permitted" }
        val request = Request.Builder()
            .url(url)
            .header("Accept", accept)
            .header("User-Agent", USER_AGENT)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} fetching $url")
            }
            return response.body?.string() ?: throw IOException("Empty response body from $url")
        }
    }
}
