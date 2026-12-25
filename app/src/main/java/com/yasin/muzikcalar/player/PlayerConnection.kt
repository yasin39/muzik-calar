package com.yasin.muzikcalar.player

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.yasin.muzikcalar.data.TrackItem

/** Ekranlar ile arka plandaki çalma servisi arasındaki bağlantı. */
class PlayerConnection(context: Context) {

    private val controllerFuture: ListenableFuture<MediaController>
    private var controller: MediaController? = null

    var currentTitle by mutableStateOf<String?>(null)
        private set
    var currentMediaId by mutableStateOf<String?>(null)
        private set
    var currentFolder by mutableStateOf("")
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var hasNext by mutableStateOf(false)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    var isConnected by mutableStateOf(false)
        private set
    var isRepeatingOne by mutableStateOf(false)
        private set
    var isShuffling by mutableStateOf(false)
        private set

    val positionMs: Long
        get() = controller?.currentPosition ?: 0L

    val durationMs: Long
        get() = controller?.duration?.takeIf { it > 0 } ?: 0L

    // Player.Listener Media3'ün kendi arayüzü; durum değişikliklerini almak için zorunlu.
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updateState()
        }
    }

    init {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync()
        controllerFuture.addListener(
            {
                val connected = controllerFuture.get()
                controller = connected
                connected.addListener(listener)
                isConnected = true
                updateState()
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    /** Listeyi verilen parçadan başlatır; başlangıç yeri serviste kalınan yerden belirlenir. */
    fun play(tracks: List<TrackItem>, index: Int) {
        val player = controller ?: return
        player.setMediaItems(toMediaItems(tracks), index, C.TIME_UNSET)
        player.prepare()
        player.play()
    }

    /** Uygulama açılışında son dinlenen parçayı çalmadan hazırlar (çalar boşsa). */
    fun prepareIfIdle(tracks: List<TrackItem>, index: Int) {
        val player = controller ?: return
        if (player.mediaItemCount > 0) {
            return
        }
        player.setMediaItems(toMediaItems(tracks), index, C.TIME_UNSET)
        player.prepare()
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    /** Çalan parçayı verilen kadar ileri (artı) ya da geri (eksi) sarar. */
    fun seekBy(offsetMs: Long) {
        val player = controller ?: return
        var target = player.currentPosition + offsetMs
        if (player.duration > 0) {
            target = target.coerceAtMost(player.duration)
        }
        player.seekTo(target.coerceAtLeast(0L))
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun toggleRepeatOne() {
        val player = controller ?: return
        player.repeatMode = if (player.repeatMode == Player.REPEAT_MODE_ONE) {
            Player.REPEAT_MODE_OFF
        } else {
            Player.REPEAT_MODE_ONE
        }
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun changeSpeed(newSpeed: Float) {
        controller?.setPlaybackSpeed(newSpeed)
    }

    /** Silinen parçayı çalma sırasından çıkarır; çalan parçaysa sıradakine geçilir. */
    fun removeFromQueue(uri: String) {
        val player = controller ?: return
        for (index in player.mediaItemCount - 1 downTo 0) {
            if (player.getMediaItemAt(index).mediaId == uri) {
                player.removeMediaItem(index)
            }
        }
    }

    /** Çalmayı durdurur, sırayı boşaltır ve hız, tekrar, karışık ayarlarını başa alır. */
    fun reset() {
        val player = controller ?: return
        player.stop()
        player.clearMediaItems()
        player.setPlaybackSpeed(1f)
        player.repeatMode = Player.REPEAT_MODE_OFF
        player.shuffleModeEnabled = false
    }

    fun release() {
        controller?.removeListener(listener)
        MediaController.releaseFuture(controllerFuture)
        controller = null
    }

    private fun toMediaItems(tracks: List<TrackItem>): List<MediaItem> {
        return tracks.map { track ->
            MediaItem.Builder()
                .setMediaId(track.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.folderName)
                        .build()
                )
                .build()
        }
    }

    private fun updateState() {
        val player = controller ?: return
        currentMediaId = player.currentMediaItem?.mediaId
        val metadata = player.currentMediaItem?.mediaMetadata
        currentTitle = metadata?.title?.toString()
        currentFolder = metadata?.artist?.toString() ?: ""
        isPlaying = player.isPlaying
        hasNext = player.hasNextMediaItem()
        speed = player.playbackParameters.speed
        isRepeatingOne = player.repeatMode == Player.REPEAT_MODE_ONE
        isShuffling = player.shuffleModeEnabled
    }
}
