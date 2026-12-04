package com.yasin.muzikcalar.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yasin.muzikcalar.R
import com.yasin.muzikcalar.data.PlaylistEntity
import com.yasin.muzikcalar.data.PlaylistWithCount

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistWithCount>,
    onOpen: (PlaylistEntity) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (PlaylistEntity) -> Unit
) {
    var showNewDialog by remember { mutableStateOf(false) }
    var playlistToDelete by remember { mutableStateOf<PlaylistEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Oynatma listeleri",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
            )
            if (playlists.isEmpty()) {
                MessageScreen(
                    text = "Henüz listen yok.\nAşağıdaki düğmeyle oluşturabilir ya da bir parçayı basılı tutup listeye ekleyebilirsin."
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(playlists, key = { it.playlist.id }) { item ->
                        ListItem(
                            modifier = Modifier.clickable { onOpen(item.playlist) },
                            headlineContent = {
                                Text(item.playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            supportingContent = { Text("${item.trackCount} parça") },
                            leadingContent = {
                                Icon(painterResource(R.drawable.ic_playlist), contentDescription = null)
                            },
                            trailingContent = {
                                IconButton(onClick = { playlistToDelete = item.playlist }) {
                                    Icon(painterResource(R.drawable.ic_delete), contentDescription = "Listeyi sil")
                                }
                            }
                        )
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { showNewDialog = true },
            icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
            text = { Text("Yeni liste") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }

    if (showNewDialog) {
        NewPlaylistDialog(
            onCreate = {
                onCreate(it)
                showNewDialog = false
            },
            onDismiss = { showNewDialog = false }
        )
    }
    val pending = playlistToDelete
    if (pending != null) {
        ConfirmDialog(
            title = "Listeyi sil",
            text = "\"${pending.name}\" listesi silinsin mi? İçindeki parçalar telefonda kalır.",
            confirmText = "Sil",
            onConfirm = {
                onDelete(pending)
                playlistToDelete = null
            },
            onDismiss = { playlistToDelete = null }
        )
    }
}
