package com.webmobile.audioplayer.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for the Song entity.
 * This interface defines all the methods used to interact with the 'songs' table
 * and its relationship with the 'albums' table.
 */
@Dao
interface SongDao {

    /**
     * Inserts a new song into the database. If there's a conflict, it replaces the existing entry.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSong(song: Song)

    /**
     * Updates an existing song in the database.
     */
    @Update
    suspend fun updateSong(song: Song)

    /**
     * Deletes a song from the database.
     */
    @Delete
    suspend fun deleteSong(song: Song)

    /**
     * Fetches a single song by its unique ID, without its album details.
     * Kept for legacy purposes. `getSongWithAlbumById` is generally preferred.
     */
    @Query("SELECT * FROM songs WHERE id = :id")
    fun getSongById(id: Long): Flow<Song?>

    /**
     * Fetches all songs that belong to a specific album.
     * @param albumId The ID of the parent album.
     */
    @Query("SELECT * FROM songs WHERE albumId = :albumId ORDER BY title ASC")
    fun getSongsForAlbum(albumId: Long): Flow<List<Song>>

    /**
     * Fetches all songs, each combined with its parent album details.
     * The @Transaction annotation is REQUIRED for relational queries to ensure they
     * are performed atomically and return consistent data.
     * This replaces the old `getAllSongs()` as it's more useful for UI display.
     */
    @Transaction
    @Query("SELECT * FROM songs ORDER BY title ASC")
    fun getAllSongsWithAlbums(): Flow<List<SongWithAlbum>>

    /**
     * Fetches a single song by its ID, combined with its parent album details.
     * The @Transaction annotation is REQUIRED here as well.
     * This is the necessary function for the EditSongScreen.
     * @param songId The ID of the song to fetch.
     */
    @Transaction
    @Query("SELECT * FROM songs WHERE id = :songId")
    fun getSongWithAlbumById(songId: Long): Flow<SongWithAlbum?>
}