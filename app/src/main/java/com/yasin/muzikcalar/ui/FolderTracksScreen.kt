package com.yasin.muzikcalar.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yasin.muzikcalar.R
import com.yasin.muzikcalar.data.TrackItem

/** Seçilen klasörün ya da oynatma listesinin parçaları, başlık ve geri tuşuyla. */
@Composable
fun FolderTracksScreen(
    folderName: String,
    tracks: List<TrackItem>,
    onBack: () -> Unit,
    onTrackClick: (Int) -> Unit,
    onToggleFavorite: (TrackItem) -> Unit,
    actions: TrackActions,
    isShuffling: Boolean,
    onToggleShuffle: () -> Unit,
    emptyText: String = "Bu klasörde parça yok.",
    showListenedMark: Boolean = true,
    onRemoveFromPlaylist: ((TrackItem) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Geri")
            }
            Text(
                text = "$folderName (${tracks.size})",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            ShuffleChip(isShuffling = isShuffling, onToggle = onToggleShuffle)
        }
        TracksScreen(
            tracks = tracks,
            emptyText = emptyText,
            onTrackClick = onTrackClick,
            onToggleFavorite = onToggleFavorite,
            actions = actions,
            showListenedMark = showListenedMark,
            onRemoveFromPlaylist = onRemoveFromPlaylist
        )
    }
}
