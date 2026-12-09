package net.badgersmc.votes.infrastructure.namemc

import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.UUID

class NameMcLikeClient {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build()

    fun liked(player: UUID): Boolean {
        val request = HttpRequest.newBuilder(
            URI.create("https://api.namemc.com/server/enthusia.net/likes?profile=$player"),
        ).timeout(Duration.ofSeconds(6)).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) throw IOException("NameMC returned HTTP ${response.statusCode()}")
        return when (response.body().trim()) {
            "true" -> true
            "false" -> false
            else -> throw IOException("NameMC response was not a JSON boolean")
        }
    }
}
