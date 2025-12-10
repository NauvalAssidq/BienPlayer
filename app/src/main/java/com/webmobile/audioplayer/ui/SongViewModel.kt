package com.webmobile.audioplayer.ui

import androidx.lifecycle.*
import com.webmobile.audioplayer.database.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SongViewModel(private val repository: SongRepository) : ViewModel() {

    /**
     * A flow of all songs, efficiently combined with their parent album details.
     * This is the preferred property for UI lists that need to display album art and other album info.
     */
    val allSongsWithAlbums: StateFlow<List<SongWithAlbum>> = repository.allSongsWithAlbums
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * A flow of all albums. Useful for screens that manage albums directly.
     */
    val allAlbums: StateFlow<List<Album>> = repository.allAlbums
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Retrieves a single song along with its parent album information.
     * This is the required function for the modernized `EditSongScreen`.
     *
     * @param songId The ID of the song to retrieve.
     * @return A Flow emitting the combined `SongWithAlbum` object, or null if not found.
     */
    fun getSongWithAlbumById(songId: Long): Flow<SongWithAlbum?> {
        return repository.getSongWithAlbumById(songId)
    }

    /**
     * Retrieves all songs belonging to a specific album.
     *
     * @param albumId The ID of the album.
     * @return A Flow emitting the list of songs for that album.
     */
    fun getSongsForAlbum(albumId: Long): Flow<List<Song>> {
        return repository.getSongsForAlbum(albumId)
    }

    /**
     * Adds a new song to the database.
     */
    fun addSong(song: Song) = viewModelScope.launch {
        repository.addSong(song)
    }

    /**
     * Updates an existing song in the database.
     */
    fun updateSong(song: Song) = viewModelScope.launch {
        repository.updateSong(song)
    }

    /**
     * Deletes a song from the database.
     */
    fun deleteSong(song: Song) = viewModelScope.launch {
        repository.deleteSong(song)
    }

    /**
     * Adds a new album to the database and returns its newly generated ID via a callback.
     */
    fun addAlbum(album: Album, onAlbumAdded: (newAlbumId: Long) -> Unit) = viewModelScope.launch {
        val newId = repository.addAlbum(album)
        onAlbumAdded(newId)
    }

    /**
     * Updates an existing album.
     * Note: This no longer needs to manually update the songs, as the relationship
     * will handle displaying the updated album data automatically.
     */
    fun updateAlbum(album: Album) = viewModelScope.launch {
        repository.updateAlbum(album)
    }

    // This is a legacy function. You may or may not need it anymore.
    // getSongWithAlbumById is generally more useful.
    fun getSongById(id: Long): Flow<Song?> = repository.getSongById(id)

    // The original `allSongs` is removed in favor of `allSongsWithAlbums`
    // as it's more broadly useful. If you specifically need a list of only
    // Song objects, you can add it back:
    // val allSongs: StateFlow<List<Song>> = repository.allSongs.stateIn(...)
}

/**
 * Factory for creating a `SongViewModel` with a constructor that takes a `SongRepository`.
 */
class SongViewModelFactory(private val repository: SongRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SongViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SongViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}