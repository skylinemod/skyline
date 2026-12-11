package dev.skylinemod.skyline.net

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

enum class OfflineMode(val displayName: String) {
    ONLINE("ONLINE"),
    SKYLINE_SERVERS_OFFLINE("LOCAL ONLY"),
    STRICT_FULL_OFFLINE("OFFLINE")
}

enum class EndpointCategory {
    SKYLINE_BACKEND,
    MARKET_DATA_API,
    THIRD_PARTY_SCAMMER_LIST
}

class OfflineModeException(val category: EndpointCategory, val mode: OfflineMode) :
    IllegalStateException("Blocked $category request while OfflineMode=$mode")

/**
 * Single privacy gate for all outbound HTTP requests in Skyline.
 * Short-circuits before opening any socket when OfflineMode restricts the target category.
 */
object NetworkGate {
    @Volatile
    var mode: OfflineMode = OfflineMode.ONLINE

    fun isAllowed(category: EndpointCategory): Boolean = when (mode) {
        OfflineMode.ONLINE -> true
        OfflineMode.SKYLINE_SERVERS_OFFLINE -> category != EndpointCategory.SKYLINE_BACKEND
        OfflineMode.STRICT_FULL_OFFLINE -> false
    }

    fun cycleMode(): OfflineMode {
        val values = OfflineMode.entries
        mode = values[(mode.ordinal + 1) % values.size]
        return mode
    }
}

object SkylineHttpClient {
    private val client: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(6))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    fun getString(url: String, category: EndpointCategory, headers: Map<String, String> = emptyMap()): Result<String> {
        val currentMode = NetworkGate.mode
        if (!NetworkGate.isAllowed(category)) {
            return Result.failure(OfflineModeException(category, currentMode))
        }
        return runCatching {
            val builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Skyline-MC26.2/0.1.0")
                .GET()
            headers.forEach { (k, v) -> builder.header(k, v) }
            val response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) {
                error("HTTP ${response.statusCode()} from $url")
            }
            response.body()
        }
    }

    fun postJson(url: String, jsonBody: String, category: EndpointCategory): Result<String> {
        val currentMode = NetworkGate.mode
        if (!NetworkGate.isAllowed(category)) {
            return Result.failure(OfflineModeException(category, currentMode))
        }
        return runCatching {
            val req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Skyline-MC26.2/0.1.0")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build()
            val response = client.send(req, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) {
                error("HTTP ${response.statusCode()} from $url")
            }
            response.body()
        }
    }
}
