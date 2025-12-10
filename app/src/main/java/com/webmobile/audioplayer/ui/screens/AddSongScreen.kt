package com.webmobile.audioplayer.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import com.webmobile.audioplayer.database.Album
import com.webmobile.audioplayer.database.Song
import com.webmobile.audioplayer.ui.SongViewModel
import java.io.File
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongScreen(
    viewModel: SongViewModel,
    onSongAdded: () -> Unit,
    onBackClick: () -> Unit
) {
    // --- All state variables and launchers are kept the same ---
    val context = LocalContext.current
    var songTitle by remember { mutableStateOf("") }
    var artistName by remember { mutableStateOf("") }
    var albumName by remember { mutableStateOf("") }
    var selectedAudioUri by remember { mutableStateOf<Uri?>(null) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isNewAlbum by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val albums by viewModel.allAlbums.collectAsStateWithLifecycle()
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImageUri = uri
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedAudioUri = it
            getAudioMetadata(context, it) { title, artist, album ->
                songTitle = title
                artistName = artist
                albumName = album
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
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
                title = { Text("Add Song", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 8.dp, color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = {
                        val audioUri = selectedAudioUri ?: return@Button
                        val audioFileUriString = copyFileToInternal(context, audioUri)?.toString() ?: return@Button
                        val imageFileUriString = selectedImageUri?.let { copyFileToInternal(context, it)?.toString() }

                        if (isNewAlbum) {
                            val newAlbum = Album(
                                name = albumName,
                                artist = artistName,
                                albumArtUri = imageFileUriString // The selected art belongs to the new album
                            )
                            viewModel.addAlbum(newAlbum) { newAlbumId ->
                                val newSong = Song(
                                    albumId = newAlbumId,
                                    title = songTitle,
                                    artist = artistName,
                                    dataUri = audioFileUriString,
                                    songArtUri = null // For new albums, the song art is implicitly the album art
                                )
                                viewModel.addSong(newSong)
                                onSongAdded()
                            }
                        } else {
                            // --- LOGIC FOR ADDING TO AN EXISTING ALBUM ---
                            selectedAlbum?.let { existingAlbum ->
                                val newSong = Song(
                                    albumId = existingAlbum.id,
                                    title = songTitle,
                                    artist = artistName, // Use the (potentially edited) artist name
                                    dataUri = audioFileUriString,
                                    songArtUri = imageFileUriString // The selected art is an override for this song only
                                )
                                viewModel.addSong(newSong)
                                onSongAdded()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    enabled = selectedAudioUri != null && songTitle.isNotBlank() && ((isNewAlbum && albumName.isNotBlank() && artistName.isNotBlank()) || (!isNewAlbum && selectedAlbum != null))
                ) {
                    Text("Save Song", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Section 1: Art
            item {
                // The header text now changes based on the context
                AnimatedContent(
                    targetState = if (isNewAlbum) "Album Art" else "Song-Specific Art (Optional)",
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                    label = "ArtHeader"
                ) { headerText ->
                    SectionHeader(headerText)
                }

                Spacer(Modifier.height(8.dp))
                val stroke = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                val borderColor = MaterialTheme.colorScheme.surfaceVariant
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
                    AsyncImage(model = selectedImageUri, contentDescription = "Cover Art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    if (selectedImageUri == null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AddPhotoAlternate, "Select Cover Art", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Text("Tap to select image", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }

            item {
                SectionHeader("Song Details")
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(value = songTitle, onValueChange = { songTitle = it }, label = { Text("Song Title", fontSize = 12.sp) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = customTextFieldColors, singleLine = true)
                Spacer(Modifier.height(16.dp))
                // Artist field is now always visible
                OutlinedTextField(value = artistName, onValueChange = { artistName = it }, label = { Text("Artist Name", fontSize = 12.sp) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = customTextFieldColors, singleLine = true)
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
                    Text("Select Audio File", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }

                AnimatedVisibility(visible = selectedAudioUri != null) {
                    Text(
                        text = "File: ${selectedAudioUri?.let { getFileName(context, it) } ?: "None"}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(24.dp))
            }

            // Section 3: Album Details
            item {
                SectionHeader("Album")
                Spacer(Modifier.height(16.dp))

                val albumOptions = listOf("Existing Album", "New Album")
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    albumOptions.forEachIndexed { index, label ->
                        val shape = when (index) {
                            0 -> RoundedCornerShape(
                                topStart = 6.dp,
                                bottomStart = 6.dp,
                                topEnd = 0.dp,
                                bottomEnd = 0.dp
                            )
                            albumOptions.lastIndex -> RoundedCornerShape(
                                topStart = 0.dp,
                                bottomStart = 0.dp,
                                topEnd = 6.dp,
                                bottomEnd = 6.dp
                            )
                            else -> RoundedCornerShape(0.dp)
                        }

                        SegmentedButton(
                            shape = shape,
                            onClick = { isNewAlbum = (index == 1) },
                            selected = (index == 1) == isNewAlbum,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(label, fontSize = 14.sp)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                AnimatedVisibility(visible = !isNewAlbum, enter = fadeIn(), exit = fadeOut()) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = selectedAlbum?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Album", fontSize = 12.sp) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = customTextFieldColors,
                            singleLine = true
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            albums.forEach { album ->
                                DropdownMenuItem(
                                    text = { Text(album.name, fontSize = 14.sp) },
                                    onClick = {
                                        selectedAlbum = album
                                        // Pre-fill artist and album name from the selected album
                                        artistName = album.artist
                                        albumName = album.name
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isNewAlbum, enter = fadeIn(), exit = fadeOut()) {
                    OutlinedTextField(value = albumName, onValueChange = { albumName = it }, label = { Text("New Album Name", fontSize = 12.sp) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = customTextFieldColors, singleLine = true)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    )
}


// --- Helper functions remain the same ---

private fun getAudioMetadata(context: Context, uri: Uri, onResult: (title: String, artist: String, album: String) -> Unit) {
    context.contentResolver.query(
        uri,
        arrayOf(android.provider.MediaStore.Audio.Media.TITLE, android.provider.MediaStore.Audio.Media.ARTIST, android.provider.MediaStore.Audio.Media.ALBUM),
        null, null, null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            val title = cursor.getString(cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.TITLE)) ?: ""
            val artist = cursor.getString(cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ARTIST)) ?: ""
            val album = cursor.getString(cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ALBUM)) ?: ""
            onResult(title, artist, album)
        }
    }
}

private fun getFileName(context: Context, uri: Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) {
                result = it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/')
        if (cut != null && cut != -1) {
            result = result?.substring(cut + 1)
        }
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
        Log.e("FileCopy", "Failed to copy file: $uri", e)
        null
    }
}