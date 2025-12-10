package com.webmobile.audioplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.webmobile.audioplayer.R
import com.webmobile.audioplayer.database.Song // onSongClick still needs this type
import com.webmobile.audioplayer.database.SongWithAlbum // The list uses this type
import com.webmobile.audioplayer.ui.SongViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongListScreen(
    viewModel: SongViewModel,
    // The click handler still passes the core Song object, which is correct
    // as the playback service likely only needs the song's direct info.
    onSongClick: (Song) -> Unit
) {
    // This correctly collects the list of combined SongWithAlbum objects
    val songsWithAlbums by viewModel.allSongsWithAlbums.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Library", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier.fillMaxSize()
        ) {
            if (songsWithAlbums.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Your library is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                // Iterate through the list of SongWithAlbum
                items(songsWithAlbums, key = { it.song.id }) { songWithAlbum ->
                    SongItem(
                        // Pass the entire SongWithAlbum object to the item composable
                        songWithAlbum = songWithAlbum,
                        onClick = { onSongClick(songWithAlbum.song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SongItem(
    // The composable now accepts the combined SongWithAlbum object
    songWithAlbum: SongWithAlbum,
    onClick: () -> Unit
) {
    // This is the new, correct logic for determining which art to display.
    // It checks for song-specific art first, then falls back to the album's art.
    val imageUri = songWithAlbum.song.songArtUri ?: songWithAlbum.album.albumArtUri

    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            // Use the correctly determined imageUri for the model
            model = imageUri,
            contentDescription = "Cover Art",
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.ic_music_placeholder),
            error = painterResource(id = R.drawable.ic_music_placeholder)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                // Get song details from the embedded song object
                text = songWithAlbum.song.title,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = songWithAlbum.song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}