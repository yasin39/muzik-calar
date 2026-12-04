package com.yasin.muzikcalar.data

import androidx.room.Embedded

data class FolderWithCount(
    @Embedded val folder: FolderEntity,
    val trackCount: Int
)

data class PlaylistWithCount(
    @Embedded val playlist: PlaylistEntity,
    val trackCount: Int
)

data class TrackItem(
    val id: Long,
    val folderId: Long,
    val uri: String,
    val title: String,
    val folderName: String,
    val lastPositionMs: Long,
    val lastPlayedAt: Long?,
    val isFavorite: Boolean,
    val isListened: Boolean
)
