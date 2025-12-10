package com.webmobile.audioplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.webmobile.audioplayer.R
import com.webmobile.audioplayer.database.Album
import com.webmobile.audioplayer.database.Song
import com.webmobile.audioplayer.database.SongWithAlbum // Make sure this is imported
import com.webmobile.audioplayer.ui.SongViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: SongViewModel,
    onAlbumClick: (Long) -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    mainScaffoldPadding: PaddingValues

) {
    val albums by viewModel.allAlbums.collectAsStateWithLifecycle()
    val songsWithAlbums by viewModel.allSongsWithAlbums.collectAsStateWithLifecycle()

    // State and behavior for the collapsing LargeTopAppBar
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Library", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                ),
                scrollBehavior = scrollBehavior
            )

        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = mainScaffoldPadding.calculateBottomPadding() + 16.dp
            )
        ) {
            if (albums.isNotEmpty()) {
                item {
                    SectionHeader("Albums")
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(albums, key = { it.id }) { album ->
                            AlbumGridItem(album = album, onClick = { onAlbumClick(album.id) })
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            // --- Songs Section ---
            if (songsWithAlbums.isNotEmpty()) {
                item {
                    SectionHeader("Songs")
                    Spacer(Modifier.height(8.dp))
                }
                items(songsWithAlbums, key = { it.song.id }) { songWithAlbum ->
                    SongListItem(
                        songWithAlbum = songWithAlbum,
                        onClick = { onSongClick(songWithAlbum.song, songsWithAlbums.map { it.song }) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                }
            }

            if (albums.isEmpty() && songsWithAlbums.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillParentMaxSize().padding(bottom = 100.dp), // Adjust padding to center better
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Your library is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// --- AESTHETICALLY ENHANCED COMPONENS ---

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun AlbumGridItem(album: Album, onClick: () -> Unit) {
    Surface( // Use Surface for elevation and shape
        modifier = Modifier.width(160.dp),
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp // Adds a subtle background color based on the theme
    ) {
        Column {
            AsyncImage(
                model = album.albumArtUri,
                contentDescription = album.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f), // No clip needed as Surface will handle it
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.ic_music_placeholder)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = album.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SongListItem(
    songWithAlbum: SongWithAlbum,
    onClick: () -> Unit
) {
    val imageUri = songWithAlbum.song.songArtUri ?: songWithAlbum.album.albumArtUri

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp), // Increased vertical padding
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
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
        Column(Modifier.weight(1f)) {
            Text(
                text = songWithAlbum.song.title,
                style = MaterialTheme.typography.bodyLarge,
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
        // Add a "more options" icon to make the item feel more interactive
        IconButton(onClick = { /* TODO: Handle more options click */ }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}