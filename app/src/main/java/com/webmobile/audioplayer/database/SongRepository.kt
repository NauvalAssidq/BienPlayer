package com.webmobile.audioplayer.database

import kotlinx.coroutines.flow.Flow

/**
 * Repository module that abstracts access to multiple data sources.
 * It handles the calls to the DAOs and provides a clean API for the ViewModel.
 */
class SongRepository(private val songDao: SongDao, private val albumDao: AlbumDao) {

    /**
     * A flow of all albums.
     */
    val allAlbums: Flow<List<Album>> = albumDao.getAllAlbums()

    /**
     * A flow of all songs, each efficiently combined with its parent album details.
     * This is the main property to be used for displaying song lists in the UI.
     */
    val allSongsWithAlbums: Flow<List<SongWithAlbum>> = songDao.getAllSongsWithAlbums()

    /**
     * Retrieves a single song along with its parent album information by its ID.
     * Required for the EditSongScreen.
     * @param songId The ID of the song to fetch.
     */
    fun getSongWithAlbumById(songId: Long): Flow<SongWithAlbum?> {
        return songDao.getSongWithAlbumById(songId)
    }

    /**
     * Retrieves all songs belonging to a specific album.
     * @param albumId The ID of the album.
     */
    fun getSongsForAlbum(albumId: Long): Flow<List<Song>> = songDao.getSongsForAlbum(albumId)

    /**
     * Retrieves a single song by its ID, without its album details.
     * This is kept for legacy purposes or simple use cases.
     * @param id The ID of the song to fetch.
     */
    fun getSongById(id: Long): Flow<Song?> = songDao.getSongById(id)


    // --- Suspending functions for database modifications ---

    suspend fun addSong(song: Song) = songDao.addSong(song)

    suspend fun updateSong(song: Song) = songDao.updateSong(song)

    suspend fun deleteSong(song: Song) = songDao.deleteSong(song)

    suspend fun addAlbum(album: Album): Long = albumDao.addAlbum(album)

    suspend fun updateAlbum(album: Album) = albumDao.updateAlbum(album)
}