package com.samson.receipe.sync

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

fun createHttpClient(): HttpClient = HttpClient(OkHttp) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            },
        )
    }
}

class SyncApi(private val client: HttpClient) {
    suspend fun list(baseUrl: String, token: String, since: Long): RecipeListResponse =
        client.get("$baseUrl/recipes") {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("since", since)
        }.body()

    suspend fun put(baseUrl: String, token: String, id: String, payload: RecipePayload): RecipeWriteResponse =
        client.put("$baseUrl/recipes/$id") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(payload)
        }.body()

    suspend fun delete(baseUrl: String, token: String, id: String): RecipeWriteResponse =
        client.delete("$baseUrl/recipes/$id") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body()
}
