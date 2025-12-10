package com.webmobile.audioplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.webmobile.audioplayer.R
import com.webmobile.audioplayer.database.SongWithAlbum
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    songWithAlbum: SongWithAlbum,
    isPlaying: Boolean,
    currentPosition: Long,
    totalDuration: Long,
    onPlayPauseClick: () -> Unit,
    onSeekBarPositionChanged: (Long) -> Unit,
    onBackClick: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit
) {
    val imageUri = songWithAlbum.song.songArtUri ?: songWithAlbum.album.albumArtUri

    var isShuffling by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(RepeatMode.OFF) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AsyncImage(
            model = imageUri,
            contentDescription = "Blurred Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.3f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                            MaterialTheme.colorScheme.background
                        ),
                        startY = 400f
                    )
                )
        )

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {},
                    navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        // Added "More Options" button for a more complete UI
                        IconButton(onClick = { /* TODO: Handle more options click */ }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            containerColor = Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 32.dp), // Increased horizontal padding for a less wide look
                horizontalAlignment = Alignment.CenterHorizontally,
                // Using Arrangement.Center to achieve the "all in the middle" layout
                verticalArrangement = Arrangement.Center
            ) {

                // Album Art (more compact)
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Cover Art",
                    modifier = Modifier
                        .fillMaxWidth(1f) // More compact art size
                        .aspectRatio(1f)
                        .shadow(elevation = 10.dp, shape = RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(id = R.drawable.ic_music_placeholder),
                    error = painterResource(id = R.drawable.ic_music_placeholder)
                )
                Spacer(Modifier.height(24.dp))

                // Song Title and Artist with refined typography
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = songWithAlbum.song.title,
                        style = MaterialTheme.typography.headlineSmall, // Scaled down
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = songWithAlbum.song.artist,
                        style = MaterialTheme.typography.titleMedium, // Scaled down
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(24.dp))

                // Minimalist Progress Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(currentPosition), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDuration(totalDuration), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(
                        value = currentPosition.toFloat(),
                        onValueChange = { onSeekBarPositionChanged(it.toLong()) },
                        valueRange = 0f..totalDuration.toFloat().coerceAtLeast(0f),
                        modifier = Modifier.fillMaxWidth(),
                        // Custom colors for a thinner, more subtle slider track
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        )
                    )
                }
                Spacer(Modifier.height(16.dp))

                // Smaller, more refined Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconToggleButton(checked = isShuffling, onCheckedChange = { isShuffling = it }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.Shuffle, "Shuffle", tint = if (isShuffling) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = onSkipPrevious, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Default.SkipPrevious, "Previous", modifier = Modifier.fillMaxSize())
                    }
                    IconButton(
                        onClick = onPlayPauseClick,
                        modifier = Modifier
                            .size(64.dp) // Smaller Play/Pause
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            "Play/Pause",
                            modifier = Modifier.fillMaxSize(0.7f),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    IconButton(onClick = onSkipNext, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Default.SkipNext, "Next", modifier = Modifier.fillMaxSize())
                    }
                    IconToggleButton(checked = repeatMode != RepeatMode.OFF, onCheckedChange = {
                        repeatMode = when (repeatMode) {
                            RepeatMode.OFF -> RepeatMode.ONE
                            RepeatMode.ONE -> RepeatMode.ALL
                            RepeatMode.ALL -> RepeatMode.OFF
                        }
                    }, modifier = Modifier.size(44.dp)) {
                        val repeatIcon = when (repeatMode) {
                            RepeatMode.OFF -> Icons.Default.Repeat
                            RepeatMode.ONE -> Icons.Default.RepeatOne
                            RepeatMode.ALL -> Icons.Default.RepeatOn
                        }
                        Icon(repeatIcon, "Repeat", tint = if (repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private enum class RepeatMode { OFF, ONE, ALL }

private fun formatDuration(millis: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) - TimeUnit.MINUTES.toSeconds(minutes)
    return String.format("%02d:%02d", minutes, seconds)
}