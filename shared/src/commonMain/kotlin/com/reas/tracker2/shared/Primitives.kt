package com.reas.tracker2.shared

import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private fun sanitize(s: String): String = s.replace("\n", " ").replace("\t", " ")

@Serializable
data class ArtistList(
    val artists: List<Artist>,
) : List<Artist> {
    val ids = artists.map { it.id }.sorted()

    override fun toString(): String = artists.joinToString(", ") { it.name }

    override fun equals(other: Any?): Boolean = other is ArtistList && other.artists == artists

    override fun hashCode(): Int = artists.hashCode()

    override val size: Int
        get() = artists.size

    override fun isEmpty(): Boolean = artists.isEmpty()

    override fun contains(element: Artist): Boolean = artists.contains(element)

    override fun iterator(): Iterator<Artist> = artists.iterator()

    override fun containsAll(elements: Collection<Artist>): Boolean = artists.containsAll(elements)

    override fun get(index: Int): Artist = artists[index]

    override fun indexOf(element: Artist): Int = artists.indexOf(element)

    override fun lastIndexOf(element: Artist): Int = artists.lastIndexOf(element)

    override fun listIterator(): ListIterator<Artist> = artists.listIterator()

    override fun listIterator(index: Int): ListIterator<Artist> = artists.listIterator(index)

    override fun subList(fromIndex: Int, toIndex: Int): List<Artist> = artists.subList(fromIndex, toIndex)
}

@Serializable
data class Artist(
    val id: Long,
    val key: String,
    val name: String,
    val mbid: String?,
) {
    init {
        require(id >= 0) { "artist id must be non-negative, but was $id" }
    }

    override fun equals(other: Any?): Boolean = other is Artist && name == other.name

    override fun hashCode(): Int = name.hashCode()
}

@Serializable
data class Album(
    val id: Long,
    val key: String,
    val name: String,
    val mbid: String?,
    val artists: ArtistList,
) {
    init {
        require(id >= 0) { "album id must be non-negative, but was $id" }
    }

    val artistsAsString: String
        get() = artists.toString()

    override fun equals(other: Any?): Boolean = other is Album && name == other.name && artists == other.artists

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + artists.hashCode()
        return result
    }
}

@Serializable
data class Track(
    val id: Long,
    val key: String,
    val name: String,
    val mbid: String?,
    val artists: ArtistList,
    private val albumObject: Album?,
) {
    init {
        require(id >= 0) { "track id must be non-negative, but was $id" }
    }

    val albumArtists: ArtistList?
        get() = albumObject?.artists
    val artistsAsString: String
        get() = artists.toString()
    val albumArtistsAsString: String?
        get() = albumObject?.artists?.toString()
    val album: String?
        get() = albumObject?.name
    val hasAlbum: Boolean
        get() = albumObject != null
    val asAlbum: Album?
        get() = albumObject

    override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (other !is Track) return false
        if (this === other) return true

        if (name != other.name) return false
        if (artists != other.artists) return false
        if (album != other.album) return false
        if (albumArtists != other.albumArtists) return false
        return true
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + artists.hashCode()
        result = 31 * result + album.hashCode()
        result = 31 * result + albumArtists.hashCode()
        return result
    }
}

@ConsistentCopyVisibility
@Serializable
data class RawArtist private constructor(
    val id: Long?,
    val name: String?,
    val mbid: String?,
) {
    companion object {
        fun create(id: Long? = null, name: String? = null, mbid: String? = null) = RawArtist(id, name?.let { sanitize(it) }, mbid)
    }
}

@Serializable
sealed class RawArtistList {
    @Serializable
    data class Raw(
        val value: String,
    ) : RawArtistList()

    @Serializable
    data class List(
        val value: kotlin.collections.List<RawArtist>,
    ) : RawArtistList()
}

@ConsistentCopyVisibility
@Serializable
data class RawAlbum private constructor(
    val id: Long?,
    val name: String?,
    val mbid: String?,
    val artists: RawArtistList?,
) {
    companion object {
        fun create(
            id: Long? = null,
            name: String? = null,
            mbid: String? = null,
            artists: RawArtistList? = null,
        ) = RawAlbum(id, name?.let { sanitize(it) }, mbid, artists)
    }
}

@ConsistentCopyVisibility
@Serializable
data class RawTrack private constructor(
    val id: Long?,
    val name: String?,
    val mbid: String?,
    val artists: RawArtistList?,
    val album: RawAlbum?,
) {
    companion object {
        fun create(
            id: Long? = null,
            name: String? = null,
            mbid: String? = null,
            artists: RawArtistList? = null,
            album: RawAlbum? = null,
        ) = RawTrack(id, name?.let { sanitize(it) }, mbid, artists, album)
    }
}

@Serializable
enum class EventState {
    PLAYING,
    STOPPED,
    PLUGGED,
}

@Serializable
data class EventInfo(
    val timestamp: Instant,
    val position: Duration,
    val state: EventState,
    val speed: Double,
) {
    val isPlaying: Boolean
        get() = state == EventState.PLAYING
}

@Serializable
data class Event(
    val metadata: Track,
    val duration: Duration,
    val info: EventInfo,
    val source: Source,
) {
    val track: String
        get() = metadata.name
    val artists: ArtistList
        get() = metadata.artists
    val albumArtists: ArtistList?
        get() = metadata.albumArtists
    val artistsAsString: String
        get() = metadata.artists.toString()
    val albumArtistsAsString: String?
        get() = metadata.albumArtists?.toString()
    val album: String?
        get() = metadata.album
    val user: String
        get() = source.user
    val client: String
        get() = source.client
    val app: String
        get() = source.app
    val session: String
        get() = source.session
    val timestamp: Instant
        get() = info.timestamp
    val position: Duration
        get() = info.position
    val isPlaying: Boolean
        get() = info.state == EventState.PLAYING
    val state: EventState
        get() = info.state
    val speed: Double
        get() = info.speed
}

@ConsistentCopyVisibility
@Serializable
data class RawEvent private constructor(
    val metadata: RawTrack,
    val duration: Duration,
    val info: EventInfo,
    val source: Source,
) {
    val timestamp: Instant
        get() = info.timestamp
    val position: Duration
        get() = info.position
    val speed: Double
        get() = info.speed
    val isPlaying: Boolean
        get() = info.state == EventState.PLAYING

    fun withPosition(newPosition: Duration): RawEvent = copy(info = info.copy(position = newPosition))

    companion object {
        fun create(
            track: RawTrack,
            duration: Duration,
            timestamp: Instant,
            position: Duration,
            isPlaying: Boolean,
            speed: Double,
            source: Source,
        ) = RawEvent(
            metadata = track,
            duration = duration.coerceAtLeast(Duration.ZERO),
            info = EventInfo(
                timestamp = timestamp,
                position = position.coerceAtLeast(Duration.ZERO),
                state = if (isPlaying) EventState.PLAYING else EventState.STOPPED,
                speed = if (speed <= 0.0) 1.0 else speed,
            ),
            source = source,
        )
    }
}

@ConsistentCopyVisibility
@Serializable
data class RawScrobble private constructor(
    val metadata: RawTrack,
    val duration: Duration,
    val timestamp: Instant,
    val timePlayed: Duration,
    val source: Source,
) {
    companion object {
        fun create(
            track: RawTrack,
            duration: Duration,
            timestamp: Instant,
            timePlayed: Duration,
            source: Source,
        ) = RawScrobble(
            metadata = track,
            duration = duration.coerceAtLeast(Duration.ZERO),
            timestamp = timestamp,
            timePlayed = timePlayed,
            source = source,
        )
    }
}

@Serializable
data class Source(
    val user: String,
    val client: String,
    val app: String,
    val session: String,
) {
    fun withoutSession() = copy(session = "")

    companion object {
        fun user(client: String, app: String) = Source("", client, app, "")

        fun local(app: String) = Source("", "", app, "")
    }
}

@Serializable
data class Scrobble(
    val id: Uuid,
    val metadata: Track,
    val isManual: Boolean,
    val isDeleted: Boolean,
    val duration: Duration,
    val timestamp: Instant,
    var timePlayed: Duration,
    val source: Source,
    val associatedEvents: MutableList<EventInfo>,
) {
    val track: String
        get() = metadata.name
    val artists: ArtistList
        get() = metadata.artists
    val albumArtists: ArtistList?
        get() = metadata.albumArtists
    val artistsAsString: String
        get() = metadata.artists.toString()
    val albumArtistsAsString: String?
        get() = metadata.albumArtists?.toString()
    val album: String?
        get() = metadata.album
    val asAlbum: Album?
        get() = metadata.asAlbum

    val user: String
        get() = source.user
    val client: String
        get() = source.client
    val app: String
        get() = source.app
    val session: String
        get() = source.session

    val lastEvent: EventInfo
        get() = associatedEvents.last()
    val lastTimestamp
        get() = lastEvent.timestamp
    val lastPosition
        get() = lastEvent.position
    val lastPlaying
        get() = lastEvent.state == EventState.PLAYING
    val isPlugged
        get() = lastEvent.state == EventState.PLUGGED
    val lastSpeed
        get() = lastEvent.speed

    val currentPosition
        get() = lastPosition + (timestamp - lastTimestamp)
    val endTimestamp
        get() = lastEvent.let { lastEvent ->
            if (durationUnknown) {
                lastEvent.timestamp + 10.minutes
            } else {
                lastEvent.timestamp + (duration - lastEvent.position) / lastEvent.speed
            }
        }

    val isNowPlaying
        get() = lastPlaying && currentPosition <= duration
    val durationUnknown
        get() = duration == Duration.ZERO

    val key
        get() = "$id"

    fun plug(timestamp: Instant, position: Duration, speed: Double) {
        associatedEvents.add(
            EventInfo(
                timestamp = timestamp,
                position = position,
                speed = speed,
                state = EventState.PLUGGED,
            ),
        )
    }

    companion object {
        @OptIn(ExperimentalUuidApi::class)
        fun fromEvent(event: Event): Scrobble =
            Scrobble(
                id = Uuid.generateV4(),
                metadata = event.metadata,
                isManual = false,
                isDeleted = false,
                duration = event.duration,
                timestamp = event.timestamp,
                timePlayed = Duration.ZERO,
                source = event.source,
                associatedEvents = mutableListOf(event.info),
            )
    }
}

@Serializable
data class ScrobbleEdit(
    val id: Uuid,
    val scrobbleId: Uuid,
    val timestamp: Instant,
    val track: Track,
    val isDeleted: Boolean,
    val reason: EditReason,
) {
    @Serializable
    sealed class EditReason {
        @Serializable
        object Initial : EditReason()

        @Serializable
        object Manual : EditReason()
    }

    companion object {
        @OptIn(ExperimentalUuidApi::class)
        fun new(scrobble: Scrobble) =
            ScrobbleEdit(
                id = Uuid.generateV4(),
                scrobbleId = scrobble.id,
                timestamp = scrobble.timestamp,
                track = scrobble.metadata,
                isDeleted = false,
                reason = EditReason.Initial,
            )

        @OptIn(ExperimentalUuidApi::class)
        fun edit(scrobble: Scrobble, newTrack: Track, reason: EditReason) =
            ScrobbleEdit(
                id = Uuid.generateV4(),
                scrobbleId = scrobble.id,
                timestamp = Clock.System.now(),
                track = newTrack,
                isDeleted = false,
                reason = reason,
            )

        @OptIn(ExperimentalUuidApi::class)
        fun delete(scrobble: Scrobble, reason: EditReason) =
            ScrobbleEdit(
                id = Uuid.generateV4(),
                scrobbleId = scrobble.id,
                timestamp = Clock.System.now(),
                track = scrobble.metadata,
                isDeleted = true,
                reason = reason,
            )
    }
}

@Serializable
data class TimePeriod(
    val start: Instant,
    val end: Instant,
) {
    companion object {
        val ALLTIME = TimePeriod(Instant.DISTANT_PAST, Instant.DISTANT_FUTURE)
    }
}
