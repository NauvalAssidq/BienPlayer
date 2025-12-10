package com.webmobile.audioplayer.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.webmobile.audioplayer.R
import com.webmobile.audioplayer.database.Album
import com.webmobile.audioplayer.database.Song
import com.webmobile.audioplayer.ui.SongViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailsScreen(
    viewModel: SongViewModel,
    albumId: Long,
    onSongClick: (Song, List<Song>) -> Unit,
    onBackClick: () -> Unit
) {
    // This data fetching logic remains the same
    val albums by viewModel.allAlbums.collectAsStateWithLifecycle()
    val album = remember(albums, albumId) { albums.find { it.id == albumId } }
    val songs by viewModel.getSongsForAlbum(albumId).collectAsState(initial = emptyList())

    val listState = rememberLazyListState()

    // A check to see if the header is visible, for animating the app bar title
    val isHeaderVisible by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    val topBarTitleAlpha by animateFloatAsState(targetValue = if (isHeaderVisible) 0f else 1f, label = "TopBarTitleAlpha")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = album?.name ?: "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alpha(topBarTitleAlpha)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            album?.let {
                LazyColumn(state = listState) {
                    item {
                        AlbumHeader(album = it)
                    }
                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                        // Pass the album down to each item to resolve artwork
                        SongListItem(
                            index = index + 1,
                            song = song,
                            album = it, // Pass the album object
                            onClick = { onSongClick(song, songs) }
                        )
                        Divider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    }
                }
            } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun AlbumHeader(album: Album) {
    // The header is now just the content, not a layout container with buttons
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp) // Slightly taller for more impact
    ) {
        AsyncImage(
            model = album.albumArtUri,
            contentDescription = "Album Art",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        // A more pronounced gradient for better text legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                        startY = 400f
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Text(
                text = album.name,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 40.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Album by ${album.artist}",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun SongListItem(index: Int, song: Song, album: Album, onClick: () -> Unit) {
    // --- THIS IS THE NEW LOGIC ---
    // Correctly determine the image URI using the fallback logic.
    val imageUri = song.songArtUri ?: album.albumArtUri

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail of the album art
        AsyncImage(
            model = imageUri,
            contentDescription = song.title,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(6.dp)),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.ic_music_placeholder),
            error = painterResource(id = R.drawable.ic_music_placeholder)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // "More options" icon for future functionality
        IconButton(onClick = { /* TODO */ }) {
            Icon(Icons.Default.MoreVert, "More Options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}