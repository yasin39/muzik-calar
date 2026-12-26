package com.yasin.muzikcalar.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.yasin.muzikcalar.R
import com.yasin.muzikcalar.data.TrackItem
import java.text.Normalizer
import java.util.Locale

/** Parçalar tabı: üstte arama kutusu, altında aramaya uyan parçalar. */
@Composable
fun AllTracksScreen(
    tracks: List<TrackItem>,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onTrackClick: (TrackItem) -> Unit,
    onToggleFavorite: (TrackItem) -> Unit,
    actions: TrackActions
) {
    if (tracks.isEmpty()) {
        MessageScreen(text = "Henüz parça yok.\nKlasörler tabından klasör ekleyebilirsin.")
        return
    }
    val focusManager = LocalFocusManager.current
    val foundTracks = remember(tracks, searchText) { filterByTitle(tracks, searchText) }

    BackHandler(enabled = searchText.isNotEmpty()) {
        onSearchTextChange("")
    }
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        OutlinedTextField(
            value = searchText,
            onValueChange = onSearchTextChange,
            placeholder = { Text("Parça ara") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = {
                if (searchText.isNotEmpty()) {
                    IconButton(onClick = { onSearchTextChange("") }) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Aramayı temizle")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
        // Arama değişince liste hep en baştan görünsün.
        key(searchText) {
            TracksScreen(
                tracks = foundTracks,
                emptyText = "\"${searchText.trim()}\" için parça bulunamadı.",
                onTrackClick = { index ->
                    focusManager.clearFocus()
                    onTrackClick(foundTracks[index])
                },
                onToggleFavorite = onToggleFavorite,
                actions = actions,
                showListenedMark = true
            )
        }
    }
}

/** Yazılan kelimelerin hepsi adında geçen parçaları bulur. */
fun filterByTitle(tracks: List<TrackItem>, searchText: String): List<TrackItem> {
    val words = simplify(searchText).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) {
        return tracks
    }
    return tracks.filter { track ->
        val title = simplify(track.title)
        words.all { it in title }
    }
}

/** Büyük/küçük harf ve Türkçe harf farkını kaldırır: "Şarkı", "SARKI" ve "sarki" aynı sayılır. */
private fun simplify(text: String): String {
    return Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)
        .replace('ı', 'i')
}
