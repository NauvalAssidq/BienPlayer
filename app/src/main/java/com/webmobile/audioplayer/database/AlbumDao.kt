package com.webmobile.audioplayer.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addAlbum(album: Album): Long

    @Update
    suspend fun updateAlbum(album: Album) // Added for editing albums

    @Query("SELECT * FROM albums ORDER BY name ASC")
    fun getAllAlbums(): Flow<List<Album>>

    @Query("SELECT * FROM songs WHERE albumId = :albumId ORDER BY id ASC")
    fun getSongsForAlbum(albumId: Long): Flow<List<Song>>
}
