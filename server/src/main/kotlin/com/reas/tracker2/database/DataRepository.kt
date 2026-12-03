package com.reas.tracker2.database

import com.reas.tracker2.internalsServer.Repository
import com.reas.tracker2.shared.*
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.time.Instant
import kotlin.uuid.Uuid

class DataRepository(
    private val db: Database,
) : Repository {
    override suspend fun <T> readTransaction(block: suspend () -> T): T =
        @Suppress("ktlint:standard:comment-wrapping")
        suspendTransaction(db/*, readOnly = true*/) { block() }

    override suspend fun <T> writeTransaction(block: suspend () -> T): T = suspendTransaction(db, readOnly = false) { block() }

    override suspend fun getArtist(key: String): Artist? =
        readTransaction {
            ArtistTable
                .selectAll()
                .where { ArtistTable.key eq key }
                .limit(1)
                .singleOrNull()
                ?.let { resultRowToArtist(it) }
        }

    override suspend fun getAlbum(key: String): Album? =
        readTransaction {
            AlbumTable
                .selectAll()
                .where { AlbumTable.key eq key }
                .limit(1)
                .singleOrNull()
                ?.let { resultRowToAlbum(it) }
        }

    override suspend fun getTrack(key: String): Track? =
        readTransaction {
            TrackTable
                .selectAll()
                .where { TrackTable.key eq key }
                .limit(1)
                .singleOrNull()
                ?.let { resultRowToTrack(it) }
        }

    override suspend fun getArtistById(id: Long): Artist? =
        readTransaction {
            getArtistsById(listOf(id)).singleOrNull()
        }

    override suspend fun getAlbumById(id: Long): Album? =
        readTransaction {
            AlbumTable
                .selectAll()
                .where { AlbumTable.id eq id }
                .limit(1)
                .singleOrNull()
                ?.let { resultRowToAlbum(it) }
        }

    override suspend fun getTrackById(id: Long): Track? =
        readTransaction {
            TrackTable
                .selectAll()
                .where { TrackTable.id eq id }
                .limit(1)
                .singleOrNull()
                ?.let { resultRowToTrack(it) }
        }

    override suspend fun insertArtist(key: String, name: String, mbid: String?): Long =
        writeTransaction {
            ArtistTable
                .insert {
                    it[ArtistTable.key] = key
                    it[ArtistTable.name] = name
                    it[ArtistTable.mbid] = mbid
                }[ArtistTable.id]
                .value
        }

    override suspend fun insertAlbum(
        key: String,
        name: String,
        mbid: String?,
        artists: ArtistList,
    ): Long =
        writeTransaction {
            AlbumTable
                .insert {
                    it[AlbumTable.key] = key
                    it[AlbumTable.name] = name
                    it[AlbumTable.mbid] = mbid
                    it[AlbumTable.artistIds] = artists.ids.joinToString(",")
                }[AlbumTable.id]
                .value
        }

    override suspend fun insertTrack(
        key: String,
        name: String,
        mbid: String?,
        artists: ArtistList,
        album: Album?,
    ): Long =
        writeTransaction {
            TrackTable
                .insert {
                    it[TrackTable.key] = key
                    it[TrackTable.name] = name
                    it[TrackTable.mbid] = mbid
                    it[TrackTable.artistIds] = artists.ids.joinToString(",")
                    it[TrackTable.albumId] = album?.id
                }[TrackTable.id]
                .value
        }

    override suspend fun associateArtistsWithAlbum(albumId: Long, artists: ArtistList) {
        writeTransaction {
            AlbumArtistCrossRefTable.batchInsert(artists) {
                this[AlbumArtistCrossRefTable.albumId] = albumId
                this[AlbumArtistCrossRefTable.artistId] = it.id
            }
        }
    }

    override suspend fun associateArtistsWithTrack(trackId: Long, artists: ArtistList) {
        writeTransaction {
            TrackArtistCrossRefTable.batchInsert(artists) {
                this[TrackArtistCrossRefTable.trackId] = trackId
                this[TrackArtistCrossRefTable.artistId] = it.id
            }
        }
    }

    override suspend fun getScrobble(id: Uuid): Scrobble? =
        readTransaction {
            val scrobble = ScrobbleTable
                .selectAll()
                .where { ScrobbleTable.id eq id }
                .singleOrNull()
            scrobble?.let { resultRowToScrobble(it) }
        }

    override suspend fun upsertScrobble(scrobble: Scrobble) {
        writeTransaction {
            val (userId, clientId) = getClientIdByName(scrobble.source.user, scrobble.source.client)
            ScrobbleTable.upsert {
                it[ScrobbleTable.id] = scrobble.id
                it[ScrobbleTable.trackId] = scrobble.metadata.id
                it[ScrobbleTable.isManual] = scrobble.isManual
                it[ScrobbleTable.isDeleted] = scrobble.isDeleted
                it[ScrobbleTable.timestamp] = scrobble.timestamp
                it[ScrobbleTable.duration] = scrobble.duration
                it[ScrobbleTable.timePlayed] = scrobble.timePlayed
                it[ScrobbleTable.lastPosition] = scrobble.lastPosition
                it[ScrobbleTable.lastPlaying] = scrobble.lastPlaying
                it[ScrobbleTable.user] = userId
                it[ScrobbleTable.client] = clientId
                it[ScrobbleTable.app] = scrobble.app
                it[ScrobbleTable.sessionId] = scrobble.session
                it[ScrobbleTable.associatedEvents] = scrobble.associatedEvents
            }
        }
    }

    override suspend fun upsertScrobbles(scrobbles: List<Scrobble>) {
        writeTransaction {
            ScrobbleTable.batchUpsert(scrobbles) { scrobble ->
                val (userId, clientId) = getClientIdByName(scrobble.source.user, scrobble.source.client)
                this[ScrobbleTable.id] = scrobble.id
                this[ScrobbleTable.trackId] = scrobble.metadata.id
                this[ScrobbleTable.isManual] = scrobble.isManual
                this[ScrobbleTable.isDeleted] = scrobble.isDeleted
                this[ScrobbleTable.timestamp] = scrobble.timestamp
                this[ScrobbleTable.duration] = scrobble.duration
                this[ScrobbleTable.timePlayed] = scrobble.timePlayed
                this[ScrobbleTable.lastPosition] = scrobble.lastPosition
                this[ScrobbleTable.lastPlaying] = scrobble.lastPlaying
                this[ScrobbleTable.user] = userId
                this[ScrobbleTable.client] = clientId
                this[ScrobbleTable.app] = scrobble.app
                this[ScrobbleTable.sessionId] = scrobble.session
                this[ScrobbleTable.associatedEvents] = scrobble.associatedEvents
            }
        }
    }

    override suspend fun updateScrobbleEvents(scrobbles: List<Scrobble>) {
        writeTransaction {
            for (scrobble in scrobbles) {
                ScrobbleTable.update({ ScrobbleTable.id eq scrobble.id }) {
                    it[ScrobbleTable.timestamp] = scrobble.timestamp
                    it[ScrobbleTable.timePlayed] = scrobble.timePlayed
                    it[ScrobbleTable.lastPosition] = scrobble.lastPosition
                    it[ScrobbleTable.lastPlaying] = scrobble.lastPlaying
                    it[ScrobbleTable.associatedEvents] = scrobble.associatedEvents
                }
            }
        }
    }

    override suspend fun getNowPlaying(): List<Scrobble> =
        writeTransaction {
            ScrobbleTable
                .selectAll()
                .where { ScrobbleTable.lastPlaying eq true }
                .andWhere { ScrobbleTable.isDeleted eq false }
                .map { resultRowToScrobble(it) }
        }

    override suspend fun getScrobbleBefore(source: Source, timestamp: Instant): Scrobble? =
        readTransaction {
            val (userId, clientId) = getClientIdByName(source.user, source.client)
            ScrobbleTable
                .selectAll()
                .where { ScrobbleTable.user eq userId }
                .andWhere { ScrobbleTable.client eq clientId }
                .andWhere { ScrobbleTable.app eq source.app }
                .andWhere { ScrobbleTable.timestamp lessEq timestamp }
                .andWhere { ScrobbleTable.isManual eq false }
                .orderBy(ScrobbleTable.timestamp, SortOrder.DESC)
                .limit(1)
                .singleOrNull()
                ?.let { resultRowToScrobble(it) }
        }

    override suspend fun getScrobbleAfter(source: Source, timestamp: Instant): Scrobble? =
        readTransaction {
            val (userId, clientId) = getClientIdByName(source.user, source.client)
            ScrobbleTable
                .selectAll()
                .where { ScrobbleTable.user eq userId }
                .andWhere { ScrobbleTable.client eq clientId }
                .andWhere { ScrobbleTable.app eq source.app }
                .andWhere { ScrobbleTable.timestamp greater timestamp }
                .andWhere { ScrobbleTable.isManual eq false }
                .orderBy(ScrobbleTable.timestamp, SortOrder.DESC)
                .limit(1)
                .singleOrNull()
                ?.let { resultRowToScrobble(it) }
        }

    override suspend fun insertEdit(edit: ScrobbleEdit) {
        writeTransaction {
            EditTable.insert {
                it[EditTable.id] = edit.id
                it[EditTable.trackId] = edit.track.id
                it[EditTable.scrobbleId] = edit.scrobbleId
                it[EditTable.isDeleted] = edit.isDeleted
                it[EditTable.timestamp] = edit.timestamp
                it[EditTable.reason] = Json.encodeToString(edit.reason)
            }
        }
    }

    override suspend fun insertEdits(edits: List<ScrobbleEdit>) {
        writeTransaction {
            EditTable.batchInsert(edits) { edit ->
                this[EditTable.id] = edit.id
                this[EditTable.trackId] = edit.track.id
                this[EditTable.scrobbleId] = edit.scrobbleId
                this[EditTable.isDeleted] = edit.isDeleted
                this[EditTable.timestamp] = edit.timestamp
                this[EditTable.reason] = Json.encodeToString(edit.reason)
            }
        }
    }

    override suspend fun getOriginalMetadata(scrobble: Scrobble): Track? =
        readTransaction {
            EditTable
                .select(EditTable.trackId)
                .where { EditTable.scrobbleId eq scrobble.id }
                .singleOrNull()
                ?.let {
                    getTrackById(it[EditTable.trackId].value)
                }
        }

    private fun getArtistsById(ids: List<Long>): ArtistList =
        ArtistList(
            ArtistTable
                .selectAll()
                .where { ArtistTable.id inList ids }
                .map { resultRowToArtist(it) },
        )

    private fun getArtistsById(ids: String): ArtistList = getArtistsById(ids.split(",").map { it.toLong() })

    private fun getUserIdByName(user: String) =
        UserTable
            .select(UserTable.id)
            .where { UserTable.name eq user }
            .single()[UserTable.id]
            .value

    private fun getClientIdByName(user: String, client: String): Pair<Uuid, Uuid> {
        val userId = getUserIdByName(user)
        val clientId = ClientTable
            .select(ClientTable.id)
            .where { ClientTable.name eq client }
            .andWhere { ClientTable.user eq userId }
            .single()[ClientTable.id]
            .value
        return userId to clientId
    }

    private fun getUserNameById(id: Uuid) =
        UserTable
            .select(UserTable.name)
            .where { UserTable.id eq id }
            .single()[UserTable.name]

    private fun getClientNameById(user: Uuid, client: Uuid): Pair<String, String> {
        val userId = getUserNameById(user)
        val clientId = ClientTable
            .select(ClientTable.name)
            .where { ClientTable.id eq client }
            .andWhere { ClientTable.user eq user }
            .single()[ClientTable.name]
        return userId to clientId
    }

    private suspend fun resultRowToScrobble(row: ResultRow): Scrobble {
        val (user, client) = getClientNameById(row[ScrobbleTable.user].value, row[ScrobbleTable.client].value)
        return Scrobble(
            id = row[ScrobbleTable.id].value,
            metadata = getTrackById(row[ScrobbleTable.trackId].value)
                ?: throw IllegalStateException("track with id ${row[ScrobbleTable.trackId]} not found"),
            isManual = row[ScrobbleTable.isManual],
            isDeleted = row[ScrobbleTable.isDeleted],
            duration = row[ScrobbleTable.duration],
            timePlayed = row[ScrobbleTable.timePlayed],
            timestamp = row[ScrobbleTable.timestamp],
            source = Source(user, client, row[ScrobbleTable.app], row[ScrobbleTable.sessionId]),
            associatedEvents = row[ScrobbleTable.associatedEvents].toMutableList(),
        )
    }

    private fun resultRowToArtist(row: ResultRow): Artist =
        Artist(
            id = row[ArtistTable.id].value,
            key = row[ArtistTable.key],
            name = row[ArtistTable.name],
            mbid = row[ArtistTable.mbid],
        )

    private fun resultRowToAlbum(row: ResultRow): Album {
        val artists = getArtistsById(row[AlbumTable.artistIds])
        return Album(
            id = row[AlbumTable.id].value,
            key = row[AlbumTable.key],
            name = row[AlbumTable.name],
            mbid = row[AlbumTable.mbid],
            artists = artists,
        )
    }

    private suspend fun resultRowToTrack(row: ResultRow): Track {
        val artists = getArtistsById(row[TrackTable.artistIds])
        val album = row[TrackTable.albumId]?.let {
            getAlbumById(it.value) ?: throw IllegalStateException("album with id ${it.value} not found")
        }
        return Track(
            id = row[TrackTable.id].value,
            key = row[TrackTable.key],
            name = row[TrackTable.name],
            mbid = row[TrackTable.mbid],
            artists = artists,
            albumObject = album,
        )
    }
}
