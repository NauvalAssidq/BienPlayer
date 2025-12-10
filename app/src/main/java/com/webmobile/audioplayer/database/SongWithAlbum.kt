package com.webmobile.audioplayer.database

import androidx.room.Embedded
import androidx.room.Relation

data class SongWithAlbum(
    @Embedded
    val song: Song,

    @Relation(
        parentColumn = "albumId",
        entityColumn = "id"
    )
    val album: Album
)