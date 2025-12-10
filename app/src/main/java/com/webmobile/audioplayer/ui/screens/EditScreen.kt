package com.webmobile.audioplayer.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.webmobile.audioplayer.database.SongWithAlbum // IMPORTANT: Use the combined class
import com.webmobile.audioplayer.ui.SongViewModel
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSongScreen(
    viewModel: SongViewModel,
    songId: Long,
    onSongUpdated: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    // Fetch the Song and its Album together. Your ViewModel/DAO needs a function for this.
    val songWithAlbum by viewModel.getSongWithAlbumById(songId).collectAsStateWithLifecycle(null)

    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }

    // State for the NEWLY selected image URI
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    // State to track if the user wants to remove the song-specific art
    var removeSongArt by remember { mutableStateOf(false) }

    // State for the audio file
    var newSelectedAudioUri by remember { mutableStateOf<Uri?>(null) }


    LaunchedEffect(songWithAlbum) {
        songWithAlbum?.song?.let {
            title = it.title
            artist = it.artist
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImageUri = uri
        if (uri != null) removeSongArt = false // If user picks a new image, don't remove it
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        newSelectedAudioUri = uri
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) audioPicker.launch("audio/*")
    }

    val customTextFieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Song", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 8.dp, color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = {
                        songWithAlbum?.song?.let { song ->
                            val finalAudioUriString = newSelectedAudioUri?.let { copyFileToInternal(context, it)?.toString() } ?: song.dataUri

                            // The new logic for updating song-specific art
                            val finalSongArtUriString = when {
                                removeSongArt -> null // User wants to remove the override, so set to null
                                selectedImageUri != null -> copyFileToInternal(context, selectedImageUri!!)?.toString() // User picked a new image
                                else -> song.songArtUri // No changes, keep the original song-specific art
                            }

                            val updatedSong = song.copy(
                                title = title,
                                artist = artist,
                                dataUri = finalAudioUriString,
                                songArtUri = finalSongArtUriString // Update the correct field
                            )
                            viewModel.updateSong(updatedSong)
                            Toast.makeText(context, "Song Updated!", Toast.LENGTH_SHORT).show()
                            onSongUpdated()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    enabled = title.isNotBlank() && songWithAlbum != null
                ) {
                    Text("Save Changes", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        if (songWithAlbum == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                item {
                    SectionHeader("Song-Specific Art (Optional)")
                    Spacer(Modifier.height(8.dp))

                    val stroke = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                    val borderColor = MaterialTheme.colorScheme.surfaceVariant

                    // This logic determines what to display: new selection, original song art, or fallback album art
                    val imageToShow = when {
                        removeSongArt -> songWithAlbum!!.album.albumArtUri?.let { Uri.parse(it) } // Show album art if removing song art
                        selectedImageUri != null -> selectedImageUri // Show newly picked image
                        songWithAlbum!!.song.songArtUri != null -> songWithAlbum!!.song.songArtUri?.let { Uri.parse(it) } // Show original song art
                        else -> songWithAlbum!!.album.albumArtUri?.let { Uri.parse(it) } // Fallback to album art
                    }

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f))
                                .clickable { imagePicker.launch("image/*") }
                                .drawBehind { drawRoundRect(color = borderColor, style = stroke, cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx())) },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(model = imageToShow, contentDescription = "Cover Art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            if (imageToShow == null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.AddPhotoAlternate, "Select Cover Art", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        // Allow removing the song-specific art if it exists
                        if (songWithAlbum!!.song.songArtUri != null && !removeSongArt) {
                            IconButton(
                                onClick = { removeSongArt = true },
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Remove song-specific art", tint = Color.White)
                            }
                        }
                    }

                    Text(
                        "This art is specific to this song. Removing it will show the album's default art.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Spacer(Modifier.height(24.dp))
                }

                item {
                    SectionHeader("Song Details")
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Song Title", fontSize = 12.sp) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = customTextFieldColors, singleLine = true)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist Name", fontSize = 12.sp) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = customTextFieldColors, singleLine = true)
                    Spacer(Modifier.height(24.dp))
                }

                item {
                    SectionHeader("Audio File")
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val permission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
                            if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) audioPicker.launch("audio/*") else permissionLauncher.launch(permission)
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Change Audio File", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    val currentAudioUri = newSelectedAudioUri ?: songWithAlbum!!.song.dataUri.let { Uri.parse(it) }
                    AnimatedVisibility(visible = true) { // Always visible to show current file
                        Text(
                            text = "File: ${getFileName(context, currentAudioUri) ?: "None"}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}


// --- Helper Functions ---
@Composable
private fun SectionHeader(title: String) {
    Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
}

private fun getFileName(context: Context, uri: Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) { result = it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/')
        if (cut != null && cut != -1) { result = result?.substring(cut + 1) }
    }
    return result
}

private fun copyFileToInternal(context: Context, uri: Uri): Uri? {
    return try {
        val mimeType = context.contentResolver.getType(uri)
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "file"
        val fileName = "${UUID.randomUUID()}.$extension"
        val destinationFile = File(context.filesDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            destinationFile.outputStream().use { output -> input.copyTo(output) }
        }
        Uri.fromFile(destinationFile)
    } catch (e: Exception) {
        Log.e("FileSaveError", "Failed to copy file: $uri", e)
        null
    }
}