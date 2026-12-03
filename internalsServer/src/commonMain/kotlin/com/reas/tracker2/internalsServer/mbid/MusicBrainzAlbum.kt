package com.reas.tracker2.internalsServer.mbid

import com.reas.tracker2.shared.RawArtist
import com.reas.tracker2.shared.RawArtistList

data class MusicBrainzArtist(
    val id: String,
    val name: String,
)

data class MusicBrainzAlbum(
    val id: String,
    val name: String,
    val artists: List<MusicBrainzArtist>,
)

data class MusicBrainzTrack(
    val id: String,
    val name: String,
    val artists: List<MusicBrainzArtist>,
    val album: MusicBrainzAlbum?,
)

fun List<MusicBrainzArtist>.toRawArtistList(): RawArtistList = RawArtistList.List(map { RawArtist.create(mbid = it.id, name = it.name) })
