package com.reas.tracker2.database.daos

import androidx.room3.*
import com.reas.tracker2.database.AlbumWithData
import com.reas.tracker2.database.TrackWithData
import com.reas.tracker2.database.entities.*

@Dao
interface TrackDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrack(track: TrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracks(tracks: List<TrackEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlbum(album: AlbumEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlbums(albums: List<AlbumEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArtist(artist: ArtistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArtists(artists: List<ArtistEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlbumArtistCrossRefs(x: List<AlbumArtistCrossRef>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrackArtistCrossRefs(x: List<TrackArtistCrossRef>)

    @Query("SELECT * FROM artists WHERE key = :key")
    suspend fun getArtist(key: String): ArtistEntity?

    @Transaction
    @Query("SELECT * FROM albums WHERE key = :key")
    suspend fun getAlbum(key: String): AlbumWithData?

    @Transaction
    @Query("SELECT * FROM tracks WHERE key = :key")
    suspend fun getTrack(key: String): TrackWithData?

    @Transaction
    @Query("SELECT * FROM tracks WHERE trackId = :id")
    suspend fun getTrackById(id: Long): TrackWithData?

    @Transaction
    @Query("SELECT * FROM albums WHERE albumId = :id")
    suspend fun getAlbumById(id: Long): AlbumWithData?

    @Transaction
    @Query("SELECT * FROM artists WHERE artistId = :id")
    suspend fun getArtistById(id: Long): ArtistEntity?
}
