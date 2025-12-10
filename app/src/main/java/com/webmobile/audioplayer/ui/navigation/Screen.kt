package com.webmobile.audioplayer.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.ui.graphics.vector.ImageVector

const val ROUTE_PLAYER = "player"
const val ROUTE_MANAGE_MUSIC = "manage_music"
const val ROUTE_MANAGE_ALBUMS = "manage_albums"
const val ROUTE_ADD_SONG = "add_song"
const val ROUTE_EDIT_SONG = "edit_song/{songId}"
const val ROUTE_EDIT_ALBUM = "edit_album/{albumId}"
const val ROUTE_ALBUM_DETAILS = "album_details/{albumId}"

const val ARG_SONG_ID = "songId"
const val ARG_ALBUM_ID = "albumId"


sealed class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Library : BottomNavItem(
        route = "library",
        label = "Library",
        selectedIcon = Icons.Filled.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic
    )

    object Profile : BottomNavItem(
        route = "profile",
        label = "Profile",
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle
    )
}