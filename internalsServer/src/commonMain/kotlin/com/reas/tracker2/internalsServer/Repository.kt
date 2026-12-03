package com.reas.tracker2.internalsServer

import com.reas.tracker2.shared.*
import kotlin.time.Instant
import kotlin.uuid.Uuid

interface Repository {
    // transactions
    suspend fun <T> readTransaction(block: suspend () -> T): T

    suspend fun <T> writeTransaction(block: suspend () -> T): T

    // operations for working with & registering raw metadata
    suspend fun getArtist(key: String): Artist?

    suspend fun getAlbum(key: String): Album?

    suspend fun getTrack(key: String): Track?

    suspend fun getArtistById(id: Long): Artist?

    suspend fun getAlbumById(id: Long): Album?

    suspend fun getTrackById(id: Long): Track?

    suspend fun insertArtist(key: String, name: String, mbid: String?): Long

    suspend fun insertAlbum(
        key: String,
        name: String,
        mbid: String?,
        artists: ArtistList,
    ): Long

    suspend fun insertTrack(
        key: String,
        name: String,
        mbid: String?,
        artists: ArtistList,
        album: Album?,
    ): Long

    suspend fun associateArtistsWithAlbum(albumId: Long, artists: ArtistList)

    suspend fun associateArtistsWithTrack(trackId: Long, artists: ArtistList)

    // scrobbles
    suspend fun getScrobble(id: Uuid): Scrobble?

    suspend fun upsertScrobble(scrobble: Scrobble)

    suspend fun upsertScrobbles(scrobbles: List<Scrobble>)

    suspend fun updateScrobbleEvents(scrobbles: List<Scrobble>)

    suspend fun getNowPlaying(): List<Scrobble>

    suspend fun getScrobbleBefore(source: Source, timestamp: Instant): Scrobble?

    suspend fun getScrobbleAfter(source: Source, timestamp: Instant): Scrobble?

    // edits
    suspend fun insertEdit(edit: ScrobbleEdit)

    suspend fun insertEdits(edits: List<ScrobbleEdit>)

    suspend fun getOriginalMetadata(scrobble: Scrobble): Track?
}
