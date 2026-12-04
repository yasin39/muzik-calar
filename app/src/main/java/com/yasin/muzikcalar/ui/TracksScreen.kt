package com.yasin.muzikcalar.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.yasin.muzikcalar.R
import com.yasin.muzikcalar.data.TrackItem

val FavoriteColor = Color(0xFFE53935)

@Composable
fun listenedColor(): Color {
    return if (isSystemInDarkTheme()) Color(0xFF81C784) else Color(0xFF2E7D32)
}

@Composable
fun positionColor(): Color {
    return if (isSystemInDarkTheme()) Color(0xFF90CAF9) else Color(0xFF1565C0)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TracksScreen(
    tracks: List<TrackItem>,
    emptyText: String,
    onTrackClick: (Int) -> Unit,
    onToggleFavorite: (TrackItem) -> Unit,
    onDeleteTrack: (TrackItem) -> Unit,
    showListenedMark: Boolean = false
) {
    if (tracks.isEmpty()) {
        MessageScreen(text = emptyText)
        return
    }
    var trackToDelete by remember { mutableStateOf<TrackItem?>(null) }
    val positionColor = positionColor()
    val listenedColor = listenedColor()
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            ListItem(
                modifier = Modifier.combinedClickable(
                    onClick = { onTrackClick(index) },
                    onLongClick = { trackToDelete = track }
                ),
                headlineContent = { Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                supportingContent = {
                    val detail = buildAnnotatedString {
                        append(track.folderName)
                        if (showListenedMark && track.isListened) {
                            append(" · ")
                            withStyle(SpanStyle(color = listenedColor)) {
                                append("✓ Dinlendi")
                            }
                        }
                        if (track.lastPositionMs > 0) {
                            append(" · ")
                            withStyle(SpanStyle(color = positionColor)) {
                                append("Kaldığın yer: ${formatTime(track.lastPositionMs)}")
                            }
                        }
                    }
                    Text(detail, maxLines = 2, overflow = TextOverflow.Ellipsis)
                },
                trailingContent = {
                    IconButton(onClick = { onToggleFavorite(track) }) {
                        if (track.isFavorite) {
                            Icon(
                                painterResource(R.drawable.ic_favorite),
                                contentDescription = "Favorilerden çıkar",
                                tint = FavoriteColor
                            )
                        } else {
                            Icon(painterResource(R.drawable.ic_favorite_border), contentDescription = "Favorilere ekle")
                        }
                    }
                }
            )
        }
    }

    val pending = trackToDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { trackToDelete = null },
            title = { Text("Parçayı sil") },
            text = { Text("\"${pending.title}\" telefondan kalıcı olarak silinsin mi? Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTrack(pending)
                    trackToDelete = null
                }) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { trackToDelete = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
fun MessageScreen(text: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}
