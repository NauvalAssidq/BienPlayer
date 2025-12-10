package com.webmobile.audioplayer

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.navigation.*
import androidx.navigation.compose.*
import coil.compose.AsyncImage
import com.webmobile.audioplayer.R
import com.webmobile.audioplayer.database.*
import com.webmobile.audioplayer.service.PlaybackService
import com.webmobile.audioplayer.ui.SongViewModel
import com.webmobile.audioplayer.ui.SongViewModelFactory
import com.webmobile.audioplayer.ui.navigation.*
import com.webmobile.audioplayer.ui.screens.*
import com.webmobile.audioplayer.ui.theme.AudioPlayerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull

class MainActivity : ComponentActivity() {
    private val database by lazy { MusicDatabase.getDatabase(this) }
    private val repository by lazy { SongRepository(database.songDao(), database.albumDao()) }
    private val viewModel: SongViewModel by viewModels { SongViewModelFactory(repository) }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AudioPlayerTheme { AudioPlayerApp(viewModel) } } }
}

@Composable
fun AudioPlayerApp(viewModel: SongViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()

    var mediaController by remember { mutableStateOf<MediaController?>(null) }
    var currentPlayingSong by remember { mutableStateOf<SongWithAlbum?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(0L) }
    var totalDuration by remember { mutableStateOf(0L) }
    val allSongsWithAlbums by viewModel.allSongsWithAlbums.collectAsStateWithLifecycle()
    var transitionedSongId by remember { mutableStateOf<Long?>(null) }

    DisposableEffect(context) {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener({
            mediaController = controllerFuture.get()
            mediaController?.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    super.onMediaItemTransition(mediaItem, reason)
                    totalDuration = mediaController?.duration?.coerceAtLeast(0L) ?: 0L
                    transitionedSongId = mediaItem?.mediaId?.toLongOrNull()
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        totalDuration = mediaController?.duration?.coerceAtLeast(0L) ?: 0L
                    }
                }
            })
        }, ContextCompat.getMainExecutor(context))
        onDispose { mediaController?.release() }
    }

    LaunchedEffect(transitionedSongId) {
        transitionedSongId?.let { id ->
            currentPlayingSong = viewModel.getSongWithAlbumById(id).firstOrNull()
        }
    }

    LaunchedEffect(isPlaying) {
        while(isPlaying) {
            currentPosition = mediaController?.currentPosition?.coerceAtLeast(0L) ?: 0L
            delay(500L)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in listOf(BottomNavItem.Library.route, BottomNavItem.Profile.route)

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(animationSpec = spring(dampingRatio = 0.8f), initialOffsetY = { it }),
                exit = slideOutVertically(animationSpec = spring(dampingRatio = 0.8f), targetOffsetY = { it })
            ) {
                Column {
                    MiniPlayer(
                        songWithAlbum = currentPlayingSong,
                        isPlaying = isPlaying,
                        progress = if(totalDuration > 0) (currentPosition.toFloat() / totalDuration.toFloat()) else 0f,
                        onPlayPauseClick = { if (isPlaying) mediaController?.pause() else mediaController?.play() },
                        onClick = { if (currentPlayingSong != null) navController.navigate(ROUTE_PLAYER) }
                    )
                    BottomNavigationBar(navController = navController)
                }
            }

        }
    )   { innerPadding ->
        AppNavHost(
            navController = navController,
            viewModel = viewModel,
            mainScaffoldPadding = innerPadding,
            onAlbumClick = { albumId -> navController.navigate(ROUTE_ALBUM_DETAILS.replace("{$ARG_ALBUM_ID}", albumId.toString())) },
            onSongClick = { song, playlist ->
                mediaController?.let {
                    currentPlayingSong = allSongsWithAlbums.find { it.song.id == song.id }
                    val mediaItems = playlist.map { s -> MediaItem.Builder().setUri(s.dataUri).setMediaId(s.id.toString()).build() }
                    it.setMediaItems(mediaItems, playlist.indexOf(song), 0)
                    it.prepare()
                    it.play()
                }
            },
            playerScreenContent = {
                currentPlayingSong?.let { songWithAlbum ->
                    PlayerScreen(
                        songWithAlbum = songWithAlbum, isPlaying = isPlaying, currentPosition = currentPosition, totalDuration = totalDuration,
                        onPlayPauseClick = { if (isPlaying) mediaController?.pause() else mediaController?.play() },
                        onSeekBarPositionChanged = { newPosition -> mediaController?.seekTo(newPosition) },
                        onBackClick = { navController.popBackStack() },
                        onSkipNext = { mediaController?.seekToNextMediaItem() },
                        onSkipPrevious = { mediaController?.seekToPreviousMediaItem() }
                    )
                }
            }
        )
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    viewModel: SongViewModel,
    mainScaffoldPadding: PaddingValues,
    onAlbumClick: (Long) -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    playerScreenContent: @Composable () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = BottomNavItem.Library.route,
    ) {
        val defaultEnter = slideInHorizontally(animationSpec = spring(stiffness = 350f), initialOffsetX = { it }) + fadeIn(animationSpec = spring())
        val defaultExit = slideOutHorizontally(animationSpec = spring(stiffness = 350f), targetOffsetX = { -it }) + fadeOut(animationSpec = spring())
        val defaultPopEnter = slideInHorizontally(animationSpec = spring(stiffness = 350f), initialOffsetX = { -it }) + fadeIn(animationSpec = spring())
        val defaultPopExit = slideOutHorizontally(animationSpec = spring(stiffness = 350f), targetOffsetX = { it }) + fadeOut(animationSpec = spring())

        composable(
            BottomNavItem.Library.route
        ) {
            LibraryScreen(
                viewModel = viewModel,
                onAlbumClick = onAlbumClick,
                onSongClick = onSongClick,
                mainScaffoldPadding = mainScaffoldPadding // Pass it here
            )
        }
        composable(
            BottomNavItem.Profile.route,
            enterTransition = { defaultEnter }, exitTransition = { defaultExit },
            popEnterTransition = { defaultPopEnter }, popExitTransition = { defaultPopExit }
        ) {
            ProfileScreen(
                onManageMusicClick = { navController.navigate(ROUTE_MANAGE_MUSIC) },
                onManageAlbumsClick = { navController.navigate(ROUTE_MANAGE_ALBUMS) }
            )
        }
        composable(
            ROUTE_MANAGE_MUSIC,
            enterTransition = { defaultEnter }, exitTransition = { defaultExit },
            popEnterTransition = { defaultPopEnter }, popExitTransition = { defaultPopExit }
        ) { ManageMusicScreen(viewModel, { songId -> navController.navigate(ROUTE_EDIT_SONG.replace("{$ARG_SONG_ID}", songId.toString())) }, { navController.navigate(ROUTE_ADD_SONG) }, { navController.popBackStack() }) }
        composable(
            ROUTE_MANAGE_ALBUMS,
            enterTransition = { defaultEnter }, exitTransition = { defaultExit },
            popEnterTransition = { defaultPopEnter }, popExitTransition = { defaultPopExit }
        ) { ManageAlbumsScreen(viewModel, { albumId -> navController.navigate(ROUTE_EDIT_ALBUM.replace("{$ARG_ALBUM_ID}", albumId.toString())) }, { navController.popBackStack() }) }
        composable(
            ROUTE_ADD_SONG,
            enterTransition = { defaultEnter }, exitTransition = { defaultExit },
            popEnterTransition = { defaultPopEnter }, popExitTransition = { defaultPopExit }
        ) { AddSongScreen(viewModel, { navController.popBackStack() }, { navController.popBackStack() }) }
        composable(
            route = ROUTE_ALBUM_DETAILS.replace("{$ARG_ALBUM_ID}", "{$ARG_ALBUM_ID}"),
            arguments = listOf(navArgument(ARG_ALBUM_ID) { type = NavType.LongType }),
            enterTransition = { defaultEnter }, exitTransition = { defaultExit },
            popEnterTransition = { defaultPopEnter }, popExitTransition = { defaultPopExit }
        ) { AlbumDetailsScreen(viewModel, it.arguments?.getLong(ARG_ALBUM_ID) ?: 0, onSongClick, { navController.popBackStack() }) }
        composable(
            route = ROUTE_EDIT_SONG.replace("{$ARG_SONG_ID}", "{$ARG_SONG_ID}"),
            arguments = listOf(navArgument(ARG_SONG_ID) { type = NavType.LongType }),
            enterTransition = { defaultEnter }, exitTransition = { defaultExit },
            popEnterTransition = { defaultPopEnter }, popExitTransition = { defaultPopExit }
        ) { EditSongScreen(viewModel, it.arguments?.getLong(ARG_SONG_ID) ?: 0, { navController.popBackStack() }, { navController.popBackStack() }) }
        composable(
            route = ROUTE_EDIT_ALBUM.replace("{$ARG_ALBUM_ID}", "{$ARG_ALBUM_ID}"),
            arguments = listOf(navArgument(ARG_ALBUM_ID) { type = NavType.LongType }),
            enterTransition = { defaultEnter }, exitTransition = { defaultExit },
            popEnterTransition = { defaultPopEnter }, popExitTransition = { defaultPopExit }
        ) { EditAlbumScreen(viewModel, it.arguments?.getLong(ARG_ALBUM_ID) ?: 0, { navController.popBackStack() }, { navController.popBackStack() }) }

        composable(
            route = ROUTE_PLAYER,
            enterTransition = { slideInVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f), initialOffsetY = { it }) + fadeIn() },
            exitTransition = { slideOutVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f), targetOffsetY = { it }) + fadeOut() }
        ) {
            playerScreenContent()
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    val items = listOf(BottomNavItem.Library, BottomNavItem.Profile)
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        items.forEach { item ->
            val isSelected = currentRoute == item.route
            NavigationBarItem(
                icon = { Icon(if (isSelected) item.selectedIcon else item.unselectedIcon, item.label) },
                label = { Text(item.label) },
                selected = isSelected,
                onClick = { navController.navigate(item.route) { popUpTo(navController.graph.startDestinationId) { saveState = true }; launchSingleTop = true; restoreState = true } },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            )
        }
    }
}


@Composable
fun MiniPlayer(
    songWithAlbum: SongWithAlbum?,
    isPlaying: Boolean,
    progress: Float,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit
) {
    AnimatedContent(
        targetState = songWithAlbum,
        label = "MiniPlayerContent",
        transitionSpec = {
            if (targetState?.song?.id != initialState?.song?.id) {
                (slideInVertically(animationSpec = spring(stiffness = 400f)) { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically(animationSpec = spring(stiffness = 400f)) { -it / 2 } + fadeOut())
            } else {
                fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
            }
        }
    ) { songData ->
        // --- FIX IS HERE ---
        if (songData != null) {
            val imageUri = songData.song.songArtUri ?: songData.album.albumArtUri
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp))
                    .clickable(onClick = onClick)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Cover Art",
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = R.drawable.ic_music_placeholder),
                        error = painterResource(id = R.drawable.ic_music_placeholder)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(songData.song.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(songData.song.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onPlayPauseClick) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                    }
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp), color = MaterialTheme.colorScheme.primary)
            }
        } else {
            // Replace the Spacer with an empty Box. This gives AnimatedContent a zero-size
            // target to animate to, preventing the "jiggle" from the Spacer's fixed height.
            Box(modifier = Modifier.fillMaxWidth())
        }
    }
}