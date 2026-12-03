package com.reas.tracker2.database.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "tracks",
    indices = [Index("key", unique = true)],
)
data class TrackEntity(
    @PrimaryKey(autoGenerate = true)
    val trackId: Long = 0,
    val key: String,
    val name: String,
    val mbid: String? = null,
    val albumId: Long? = null,
    val artistIds: List<Long>,
)

@Entity(
    tableName = "albums",
    indices = [Index("key", unique = true)],
)
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true)
    val albumId: Long = 0,
    val key: String,
    val name: String,
    val mbid: String? = null,
    val artistIds: List<Long>,
)

@Entity(
    tableName = "artists",
    indices = [Index("key", unique = true)],
)
data class ArtistEntity(
    @PrimaryKey(autoGenerate = true)
    val artistId: Long = 0,
    val key: String,
    val name: String,
    val mbid: String? = null,
)

@Entity(
    tableName = "track_artists",
    primaryKeys = ["trackId", "artistId"],
    indices = [Index(value = ["artistId"])],
)
data class TrackArtistCrossRef(
    val trackId: Long,
    val artistId: Long,
)

@Entity(
    tableName = "album_artists",
    primaryKeys = ["albumId", "artistId"],
    indices = [Index(value = ["artistId"])],
)
data class AlbumArtistCrossRef(
    val albumId: Long,
    val artistId: Long,
)
