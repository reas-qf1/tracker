package com.reas.tracker2.internalsServer

import com.reas.tracker2.internalsServer.mbid.MusicBrainzClient
import com.reas.tracker2.internalsServer.mbid.SuspendLazy
import com.reas.tracker2.internalsServer.mbid.toRawArtistList
import com.reas.tracker2.shared.*
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class LocalServer(
    private val repository: Repository,
    private val eventProcessor: EventProcessor,
    private val holePlugger: HolePlugger,
    private val musicBrainz: MusicBrainzClient,
) : ServerContract {
    private val logger = KotlinLogging.logger { }

    suspend fun startup() {
        holePlugger.cancelAll()
        holePlugger.register(repository.getNowPlaying())
    }

    override suspend fun submit(events: List<RawEvent>): List<Scrobble> =
        repository.writeTransaction {
            val registeredEvents = events.map { event -> register(event) }
            val (newScrobbles, updatedScrobbles, pluggedScrobbles) = eventProcessor.process(registeredEvents)
            logger.debug {
                "${newScrobbles.size} new scrobbles, " +
                    "${updatedScrobbles.size} updated scrobbles, " +
                    "${pluggedScrobbles.size} plugged scrobbles"
            }

            repository.upsertScrobbles(newScrobbles)
            repository.updateScrobbleEvents(updatedScrobbles + pluggedScrobbles)
            repository.insertEdits(newScrobbles.map { play -> ScrobbleEdit.new(play) })

            holePlugger.register(newScrobbles)
            holePlugger.register(updatedScrobbles)
            holePlugger.register(pluggedScrobbles)

            return@writeTransaction (newScrobbles + updatedScrobbles)
                .filter { scrobble -> !scrobble.isDeleted }
                .map { refreshEdits(it) }
        }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun submitManual(scrobbles: List<RawScrobble>): List<Scrobble> =
        repository.writeTransaction {
            val registered = scrobbles.map { scrobble ->
                Scrobble(
                    id = Uuid.generateV4(),
                    metadata = registerTrack(scrobble.metadata),
                    isManual = true,
                    isDeleted = false,
                    duration = scrobble.duration,
                    timestamp = scrobble.timestamp,
                    timePlayed = scrobble.timePlayed,
                    source = scrobble.source,
                    associatedEvents = mutableListOf(
                        EventInfo(
                            timestamp = scrobble.timestamp,
                            position = Duration.ZERO,
                            state = EventState.STOPPED,
                            speed = 1.0,
                        ),
                    ),
                )
            }
            repository.upsertScrobbles(registered)
            return@writeTransaction registered
        }

    private fun separateArtists(artists: String): List<String> = artists.split(" & ")

    private suspend fun registerArtist(artist: RawArtist): Artist {
        artist.id?.let { id ->
            return repository.getArtistById(id)
                ?: throw IllegalStateException("Artist with id $id not found")
        }

        artist.mbid?.let { mbid ->
            val key = "mbid:$mbid"
            return repository.getArtist(key) ?: run {
                val name = artist.name ?: musicBrainz.lookupArtist(mbid).name
                val id = repository.insertArtist(key, name, mbid)
                Artist(id, key, name, mbid)
            }
        }

        if (artist.name == null) {
            throw IllegalArgumentException("artist name expected but not provided")
        }

        val key = "name:${artist.name!!.lowercase()}"
        return repository.getArtist(key) ?: run {
            val id = repository.insertArtist(key, artist.name!!, null)
            Artist(id, key, artist.name!!, null)
        }
    }

    private suspend fun registerArtists(artists: RawArtistList): ArtistList =
        when (artists) {
            is RawArtistList.List -> ArtistList(artists.value.map { registerArtist(it) })

            is RawArtistList.Raw -> ArtistList(
                separateArtists(artists.value).map { registerArtist(RawArtist.create(name = it)) },
            )
        }

    private suspend fun registerAlbum(album: RawAlbum): Album {
        album.id?.let { id ->
            return repository.getAlbumById(id)
                ?: throw IllegalStateException("Album with id $id not found")
        }

        album.mbid?.let { mbid ->
            val key = "mbid:$mbid"
            return repository.getAlbum(key) ?: run {
                val mbAlbum = SuspendLazy { musicBrainz.lookupAlbum(mbid) }
                val name = album.name ?: mbAlbum().name
                val artists = registerArtists(
                    album.artists ?: mbAlbum().artists.toRawArtistList(),
                )
                val albumId = repository.insertAlbum(key, name, mbid, artists)
                repository.associateArtistsWithAlbum(albumId, artists)
                Album(albumId, key, name, mbid, artists)
            }
        }

        if (album.name == null) {
            throw IllegalArgumentException("album name expected but not provided")
        }
        if (album.artists == null) {
            throw IllegalArgumentException("album artists expected but not provided")
        }
        val artists = registerArtists(album.artists!!)
        val key = "name:${album.name!!.lowercase()}:${artists.ids.joinToString(",")}"
        return repository.getAlbum(key) ?: run {
            val albumId = repository.insertAlbum(key, album.name!!, null, artists)
            repository.associateArtistsWithAlbum(albumId, artists)
            Album(albumId, key, album.name!!, null, artists)
        }
    }

    // TODO: make private when edit contract is implemented
    suspend fun registerTrack(track: RawTrack): Track {
        track.id?.let { id ->
            return repository.getTrackById(id)
                ?: throw IllegalStateException("Track with id $id not found")
        }

        track.mbid?.let { mbid ->
            val key = "mbid:$mbid"
            return repository.getTrack(key) ?: run {
                val mbTrack = SuspendLazy { musicBrainz.lookupTrack(mbid) }
                val name = track.name ?: mbTrack().name
                val artists = registerArtists(
                    track.artists ?: mbTrack().artists.toRawArtistList(),
                )
                val album = (
                    track.album ?: mbTrack().album?.let {
                        RawAlbum.create(
                            name = it.name,
                            mbid = it.id,
                            artists = it.artists.toRawArtistList(),
                        )
                    }
                )?.let { registerAlbum(it) }
                val trackId = repository.insertTrack(key, name, mbid, artists, album)
                repository.associateArtistsWithTrack(trackId, artists)
                Track(trackId, key, name, mbid, artists, album)
            }
        }

        if (track.name == null) {
            throw IllegalArgumentException("track name expected but not provided")
        }
        if (track.artists == null) {
            throw IllegalArgumentException("track artists expected but not provided")
        }

        val artistList = registerArtists(track.artists!!)
        val album = track.album?.let { registerAlbum(it) }
        val key = "name:${track.name!!.lowercase()}:${artistList.ids.joinToString(",")}:${album?.id ?: 0}"
        return repository.getTrack(key) ?: run {
            val trackId = repository.insertTrack(key, track.name!!, null, artistList, album)
            repository.associateArtistsWithTrack(trackId, artistList)
            Track(trackId, key, track.name!!, null, artistList, album)
        }
    }

    suspend fun register(event: RawEvent): Event =
        Event(
            metadata = registerTrack(event.metadata),
            duration = event.duration,
            info = event.info,
            source = event.source,
        )

    private suspend fun refreshEdits(scrobble: Scrobble): Scrobble =
        repository.getScrobble(scrobble.id)
            ?: throw IllegalStateException("can't find scrobble by id ${scrobble.id}")
}
