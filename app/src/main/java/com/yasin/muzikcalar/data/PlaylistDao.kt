package com.yasin.muzikcalar.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PlaylistDao {

    @Query(
        "SELECT playlists.*, " +
            "(SELECT COUNT(*) FROM playlist_tracks INNER JOIN tracks ON tracks.id = playlist_tracks.trackId " +
            "WHERE playlist_tracks.playlistId = playlists.id) AS trackCount " +
            "FROM playlists ORDER BY name COLLATE NOCASE"
    )
    abstract fun observeWithCounts(): Flow<List<PlaylistWithCount>>

    @Query(
        "SELECT tracks.id, tracks.folderId, tracks.uri, tracks.title, folders.name AS folderName, " +
            "tracks.lastPositionMs, tracks.lastPlayedAt, tracks.isFavorite, tracks.isListened " +
            "FROM playlist_tracks " +
            "INNER JOIN tracks ON tracks.id = playlist_tracks.trackId " +
            "INNER JOIN folders ON folders.id = tracks.folderId " +
            "WHERE playlist_tracks.playlistId = :playlistId ORDER BY playlist_tracks.position"
    )
    abstract fun observeTracks(playlistId: Long): Flow<List<TrackItem>>

    @Insert
    abstract suspend fun insert(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    abstract suspend fun deletePlaylistRow(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    abstract suspend fun deleteEntries(playlistId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    abstract suspend fun nextPosition(playlistId: Long): Int

    /** Parça listede zaten varsa tekrar eklenmez. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEntry(entry: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    abstract suspend fun removeTrack(playlistId: Long, trackId: Long)

    @Transaction
    open suspend fun addTrack(playlistId: Long, trackId: Long) {
        insertEntry(PlaylistTrackEntity(playlistId, trackId, nextPosition(playlistId)))
    }

    @Transaction
    open suspend fun deletePlaylist(playlistId: Long) {
        deleteEntries(playlistId)
        deletePlaylistRow(playlistId)
    }
}
