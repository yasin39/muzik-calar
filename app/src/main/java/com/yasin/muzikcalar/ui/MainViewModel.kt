package com.yasin.muzikcalar.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yasin.muzikcalar.data.AppDatabase
import com.yasin.muzikcalar.data.FolderEntity
import com.yasin.muzikcalar.data.FolderWithCount
import com.yasin.muzikcalar.data.PlaylistEntity
import com.yasin.muzikcalar.data.PlaylistWithCount
import com.yasin.muzikcalar.data.TrackEntity
import com.yasin.muzikcalar.data.TrackItem
import com.yasin.muzikcalar.player.PlayerConnection
import com.yasin.muzikcalar.player.SleepTimer
import com.yasin.muzikcalar.scan.FolderScanner
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.get(application)
    private val scanner = FolderScanner(application)
    private val collator = Collator.getInstance(Locale.forLanguageTag("tr-TR"))
    private val scanning = MutableStateFlow(false)

    val tracks: StateFlow<List<TrackItem>> = database.trackDao().observeAll()
        .map { list -> list.sortedWith(compareBy(collator) { it.title }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTracks: StateFlow<List<TrackItem>> = database.trackDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<TrackItem>> = database.trackDao().observeFavorites()
        .map { list -> list.sortedWith(compareBy(collator) { it.title }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithCount>> = database.playlistDao().observeWithCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderWithCount>> = database.folderDao().observeWithCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isScanning: StateFlow<Boolean> = scanning

    val player = PlayerConnection(application)

    init {
        restoreLastSession()
    }

    fun playTrack(index: Int) {
        player.play(tracks.value, index)
    }

    fun playRecent(index: Int) {
        player.play(recentTracks.value, index)
    }

    fun playList(list: List<TrackItem>, index: Int) {
        player.play(list, index)
    }

    fun playFavorite(index: Int) {
        player.play(favoriteTracks.value, index)
    }

    /** Parçanın dosyasını telefondan kalıcı olarak siler. */
    fun deleteTrack(track: TrackItem) {
        viewModelScope.launch {
            player.removeFromQueue(track.uri)
            val deleted = withContext(Dispatchers.IO) {
                try {
                    DocumentsContract.deleteDocument(
                        getApplication<Application>().contentResolver,
                        Uri.parse(track.uri)
                    )
                } catch (e: Exception) {
                    false
                }
            }
            val message = if (deleted) {
                database.trackDao().deleteById(track.id)
                "\"${track.title}\" silindi."
            } else {
                "Parça silinemedi. Bu klasör eski sürümde eklendiyse, Klasörler tabından kaldırıp yeniden ekle."
            }
            Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
        }
    }

    fun playlistTracks(playlistId: Long): Flow<List<TrackItem>> {
        return database.playlistDao().observeTracks(playlistId)
    }

    fun createPlaylist(name: String, trackToAdd: TrackItem?) {
        viewModelScope.launch {
            val id = database.playlistDao().insert(PlaylistEntity(name = name))
            if (trackToAdd != null) {
                database.playlistDao().addTrack(id, trackToAdd.id)
                showMessage("\"$name\" listesine eklendi.")
            }
        }
    }

    fun addToPlaylist(playlistId: Long, track: TrackItem) {
        viewModelScope.launch {
            database.playlistDao().addTrack(playlistId, track.id)
            val name = playlists.value.find { it.playlist.id == playlistId }?.playlist?.name ?: ""
            showMessage("\"$name\" listesine eklendi.")
        }
    }

    fun removeFromPlaylist(playlistId: Long, track: TrackItem) {
        viewModelScope.launch {
            database.playlistDao().removeTrack(playlistId, track.id)
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            database.playlistDao().deletePlaylist(playlist.id)
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
    }

    fun toggleListened(track: TrackItem) {
        viewModelScope.launch {
            database.trackDao().setListened(track.id, !track.isListened)
        }
    }

    fun toggleFavorite(track: TrackItem) {
        viewModelScope.launch {
            database.trackDao().setFavorite(track.id, !track.isFavorite)
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    fun addFolder(treeUri: Uri) {
        viewModelScope.launch {
            scanning.value = true
            try {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                    val folder = FolderEntity(uri = treeUri.toString(), name = scanner.getFolderName(treeUri))
                    val id = database.folderDao().insert(folder)
                    if (id != -1L) {
                        scanFolder(folder.copy(id = id))
                    }
                }
            } finally {
                scanning.value = false
            }
        }
    }

    fun removeFolder(folder: FolderEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.trackDao().deleteByFolder(folder.id)
                database.folderDao().delete(folder)
                try {
                    getApplication<Application>().contentResolver.releasePersistableUriPermission(
                        Uri.parse(folder.uri),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: SecurityException) {
                    // İzin zaten yoksa yapacak bir şey yok.
                }
            }
        }
    }

    fun rescanAll() {
        if (scanning.value) {
            return
        }
        viewModelScope.launch {
            scanning.value = true
            try {
                withContext(Dispatchers.IO) {
                    for (folder in database.folderDao().getAll()) {
                        scanFolder(folder)
                    }
                }
            } finally {
                scanning.value = false
            }
        }
    }

    /** Uygulamayı ilk kurulduğu boş hâle getirir. Telefondaki ses dosyalarına dokunmaz. */
    fun resetAll() {
        viewModelScope.launch {
            // Süren tarama silinen klasöre parça eklemeye çalışmasın diye önce bitmesini bekle.
            while (scanning.value) {
                scanning.first { !it }
            }
            scanning.value = true
            try {
                SleepTimer.cancel()
                player.reset()
                withContext(Dispatchers.IO) {
                    database.clearAllTables()
                    releaseFolderPermissions()
                }
                showMessage("Müzik çalar sıfırlandı.")
            } finally {
                scanning.value = false
            }
        }
    }

    private fun releaseFolderPermissions() {
        val resolver = getApplication<Application>().contentResolver
        for (permission in resolver.persistedUriPermissions) {
            var flags = 0
            if (permission.isReadPermission) {
                flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            if (permission.isWritePermission) {
                flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            }
            resolver.releasePersistableUriPermission(permission.uri, flags)
        }
    }

    /** Uygulama açılınca son dinlenen parçayı, kalınan yerde duraklatılmış olarak hazırlar. */
    private fun restoreLastSession() {
        viewModelScope.launch {
            val lastUri = database.trackDao().getLastPlayedUri() ?: return@launch
            snapshotFlow { player.isConnected }.first { it }
            val list = tracks.first { it.isNotEmpty() }
            val index = list.indexOfFirst { it.uri == lastUri }
            if (index >= 0) {
                player.prepareIfIdle(list, index)
            }
        }
    }

    private suspend fun scanFolder(folder: FolderEntity) {
        try {
            val files = scanner.scan(Uri.parse(folder.uri))
            val tracks = files.map { TrackEntity(folderId = folder.id, uri = it.uri, title = it.title) }
            database.trackDao().syncFolder(folder.id, tracks)
        } catch (e: SecurityException) {
            // Klasöre erişim izni kalkmış ya da klasör silinmiş; mevcut listeyi koru.
        } catch (e: IllegalArgumentException) {
            // Klasör artık bulunamıyor; mevcut listeyi koru.
        }
    }
}
