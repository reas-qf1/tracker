package com.reas.tracker2.internalsServer.mbid

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class MBArtistResponse(
    val id: String,
    val name: String,
) {
    fun toMBArtist() =
        MusicBrainzArtist(
            id = id,
            name = name,
        )
}

@Serializable
private data class MBArtistCredit(
    val artist: MBArtistResponse,
)

@Serializable
private data class MBAlbumResponse(
    val id: String,
    val title: String,
    @SerialName("artist-credit") val artists: List<MBArtistCredit>,
) {
    fun toMBAlbum() =
        MusicBrainzAlbum(
            id = id,
            name = title,
            artists = artists.map { it.artist.toMBArtist() },
        )
}

@Serializable
private data class MBTrackResponse(
    val id: String,
    val title: String,
    @SerialName("artist-credit") val artists: List<MBArtistCredit>,
    val releases: List<MBAlbumResponse>,
) {
    fun toMBTrack() =
        MusicBrainzTrack(
            id = id,
            name = title,
            artists = artists.map { it.artist.toMBArtist() },
            album = releases.firstOrNull()?.toMBAlbum(),
        )
}

class MusicBrainzClient {
    private val log = KotlinLogging.logger {}

    private val client = HttpClient(CIO) {
        install(UserAgent) {
            agent = "Tracker2/1.0 { reas.qf0@gmail.com }"
        }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                },
            )
        }
        install(HttpRequestRetry) {
            retryOnServerErrors(maxRetries = 3)
            constantDelay(1000)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 3000
        }
        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    log.debug { message }
                }
            }
            level = LogLevel.INFO
        }
    }

    private suspend inline fun <reified T> mbrequest(crossinline url: URLBuilder.() -> Unit): T {
        val response = client.get {
            url {
                protocol = URLProtocol.HTTPS
                host = "musicbrainz.org"
                appendPathSegments("ws", "2")
                parameters.append("fmt", "json")
                url()
            }
        }
        if (!response.status.isSuccess()) {
            log.debug { "Request failed. Returned status code: ${response.status.value}" }
            throw RuntimeException("Request failed. Returned status code: ${response.status.value}")
        }
        try {
            val deserialized = response.body<T>()
            return deserialized
        } catch (e: JsonConvertException) {
            log.debug { "Request failed. Output is not in expected format." }
            throw RuntimeException("Request failed. Output is not in expected format.")
        }
    }

    suspend fun lookupArtist(mbid: String): MusicBrainzArtist {
        log.debug { "looking up artist $mbid" }
        val response: MBArtistResponse = mbrequest {
            appendPathSegments("artist", mbid)
        }
        return response.toMBArtist()
    }

    suspend fun lookupAlbum(mbid: String): MusicBrainzAlbum {
        log.debug { "looking up album $mbid" }
        val response: MBAlbumResponse = mbrequest {
            appendPathSegments("release", mbid)
            parameters.append("inc", "artist-credits")
        }
        return response.toMBAlbum()
    }

    suspend fun lookupTrack(mbid: String): MusicBrainzTrack {
        log.debug { "looking up track $mbid" }
        val response: MBTrackResponse = mbrequest {
            appendPathSegments("recording", mbid)
            parameters.append("inc", "releases+artist-credits")
        }
        return response.toMBTrack()
    }
}
