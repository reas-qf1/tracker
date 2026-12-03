package com.reas.tracker2.api.v1.primitives

import com.reas.tracker2.api.helpers.DurationSerializer
import com.reas.tracker2.api.helpers.TimestampSerializer
import com.reas.tracker2.shared.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlin.time.Duration
import kotlin.time.Instant

@Serializable
data class SubmitUnitV1(
    val track: MetadataObjectV1,
    val artist: String? = null,
    val artists: List<MetadataObjectV1>? = null,
    val album: MetadataObjectV1? = null,
    val albumArtist: String? = null,
    val albumArtists: List<MetadataObjectV1>? = null,
    val isPlaying: Boolean? = null,
    @Serializable(with = TimestampSerializer::class)
    val timestamp: Instant,
    @Serializable(with = DurationSerializer::class)
    val position: Duration? = null,
    @Serializable(with = DurationSerializer::class)
    val duration: Duration? = null,
    @Serializable(with = DurationSerializer::class)
    val timePlayed: Duration? = null,
    val speed: Double = 1.0,
    val app: String? = null,
    val sessionId: String? = null,
    val other: JsonObject? = null,
) {
    init {
        require(artist == null || artists == null) { "artist and artists cannot be provided at the same time" }
        require(artist == null || artist.isNotBlank()) { "artist cannot be blank" }
        require(artists == null || artists.isNotEmpty()) { "artists cannot be empty" }
        if (album != null) {
            require(albumArtist == null || albumArtists == null) { "albumArtist and albumArtists cannot be provided at the same time" }
            require(albumArtist == null || albumArtist.isNotBlank()) { "albumArtist cannot be blank" }
            require(albumArtists == null || albumArtists.isNotEmpty()) { "albumArtists cannot be empty" }
        }
    }

    fun toEvent(username: String, clientName: String): RawEvent {
        require(timePlayed == null) { "timePlayed cannot be used for event-based scrobbling" }
        require(isPlaying != null) { "isPlaying must be used for event-based scrobbling" }
        require((position == null && duration == null) || (position != null && duration != null)) {
            "position and duration must be either both specified or both omitted for event-based scrobbling"
        }
        return RawEvent.create(
            track = toRawTrack(),
            duration = duration ?: Duration.ZERO,
            timestamp = timestamp,
            position = position ?: Duration.ZERO,
            isPlaying = isPlaying,
            speed = speed,
            source = Source(username, clientName, app ?: "", sessionId ?: ""),
        )
    }

    fun toScrobble(username: String, clientName: String): RawScrobble {
        require(position == null) { "position cannot be used for manual scrobbling" }
        require(isPlaying == null) { "isPlaying cannot be used for manual scrobbling" }
        require(timePlayed != null || duration != null) { "either timePlayed or duration must be passed for manual scrobbling" }
        return RawScrobble.create(
            track = toRawTrack(),
            duration = duration ?: Duration.ZERO,
            timestamp = timestamp,
            timePlayed = timePlayed ?: duration!!,
            source = Source(username, clientName, app ?: "", sessionId ?: ""),
        )
    }

    private fun toRawTrack() =
        RawTrack.create(
            id = track.id,
            name = track.name,
            mbid = track.mbid,
            artists = artistList(artist, artists),
            album = if (album != null) {
                RawAlbum.create(
                    id = album.id,
                    name = album.name,
                    mbid = album.mbid,
                    artists = artistList(albumArtist ?: artist, albumArtists ?: artists),
                )
            } else {
                null
            },
        )

    companion object {
        private fun artistList(raw: String?, list: List<MetadataObjectV1>?): RawArtistList? =
            if (raw == null && list == null) {
                null
            } else if (raw != null) {
                RawArtistList.Raw(raw)
            } else {
                RawArtistList.List(
                    list!!.map { artist ->
                        RawArtist.create(
                            id = artist.id,
                            mbid = artist.mbid,
                            name = artist.name,
                        )
                    },
                )
            }
    }
}
