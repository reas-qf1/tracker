package com.reas.tracker2.api.v1.primitives

import com.reas.tracker2.api.helpers.DurationSerializer
import com.reas.tracker2.api.helpers.TimestampSerializer
import com.reas.tracker2.shared.Scrobble
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class ScrobbleV1(
    val id: Uuid,
    val track: MetadataObjectResponseV1,
    val artists: List<MetadataObjectResponseV1>,
    val album: MetadataObjectResponseV1? = null,
    val albumArtists: List<MetadataObjectResponseV1>? = null,
    val isPlaying: Boolean,
    @Serializable(with = TimestampSerializer::class)
    val timestamp: Instant,
    @Serializable(with = DurationSerializer::class)
    val timePlayed: Duration,
    @Serializable(with = DurationSerializer::class)
    val duration: Duration,
    val device: String,
    val app: String,
    val other: JsonObject? = null,
) {
    companion object {
        fun from(scrobble: Scrobble) =
            ScrobbleV1(
                id = scrobble.id,
                track = MetadataObjectResponseV1(
                    id = scrobble.metadata.id,
                    mbid = scrobble.metadata.mbid,
                    name = scrobble.track,
                ),
                artists = scrobble.artists.map { artist ->
                    MetadataObjectResponseV1(
                        id = artist.id,
                        mbid = artist.mbid,
                        name = artist.name,
                    )
                },
                album = scrobble.asAlbum?.let {
                    MetadataObjectResponseV1(
                        id = it.id,
                        mbid = it.mbid,
                        name = it.name,
                    )
                },
                albumArtists = scrobble.albumArtists?.map { artist ->
                    MetadataObjectResponseV1(
                        id = artist.id,
                        mbid = artist.mbid,
                        name = artist.name,
                    )
                },
                isPlaying = scrobble.lastPlaying,
                timestamp = scrobble.timestamp,
                timePlayed = scrobble.timePlayed,
                duration = scrobble.duration,
                device = scrobble.client,
                app = scrobble.app,
            )
    }
}
