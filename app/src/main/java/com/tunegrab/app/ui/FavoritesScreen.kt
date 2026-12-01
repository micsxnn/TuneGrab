package com.tunegrab.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tunegrab.app.FavoritesStore
import com.tunegrab.app.PlayerActivity
import com.tunegrab.app.R
import com.tunegrab.app.theme.GoldTheme
import com.tunegrab.app.ui.motion.MotionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Aba Favoritos em Compose: músicas guardadas com o coração.
 * Favorito remoto (link do YouTube) volta pro fluxo do Início e pode ser
 * baixado de novo; favorito local (content:// ou file://) toca direto.
 */
@Composable
fun FavoritesScreen(
    onPlayRemote: (String) -> Unit,
    onDownloadRemote: (String) -> Unit
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<FavoritesStore.Fav>>(emptyList()) }

    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) { FavoritesStore.all(context) }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 16.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.fav_title),
                style = MaterialTheme.typography.titleLarge,
                color = GoldTheme.OnBackground,
                modifier = Modifier.weight(1f)
            )
            if (items.isNotEmpty()) {
                Text(
                    if (items.size == 1) stringResource(R.string.fav_count_one)
                    else stringResource(R.string.fav_count_many, items.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant
                )
            }
        }

        if (items.isEmpty()) {
            EmptyFavorites(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            )
        } else {
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(items, key = { _, fav -> fav.url }) { index, fav ->
                    MotionItem(index) {
                    FavoriteCard(
                        fav = fav,
                        onOpen = {
                            if (isLocal(fav)) playLocal(context, fav) else onPlayRemote(fav.url)
                        },
                        onDownload = { onDownloadRemote(fav.url) },
                        onRemove = {
                            FavoritesStore.remove(context, fav.url)
                            items = items.filter { it.url != fav.url }
                            Toast.makeText(context, R.string.fav_removed, Toast.LENGTH_SHORT).show()
                        }
                    )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFavorites(modifier: Modifier = Modifier) {
    Column(
        modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(96.dp)
                .background(GoldTheme.PrimaryContainer, RoundedCornerShape(48.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_heart),
                contentDescription = null,
                tint = GoldTheme.OnPrimaryContainer,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            stringResource(R.string.fav_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = GoldTheme.OnBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.fav_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = GoldTheme.OnSurfaceVariant
        )
    }
}

@Composable
private fun FavoriteCard(
    fav: FavoritesStore.Fav,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onRemove: () -> Unit
) {
    val local = isLocal(fav)
    Card(
        colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(if (fav.isVideo) R.drawable.ic_movie else R.drawable.ic_music_note),
                contentDescription = null,
                tint = GoldTheme.Primary,
                modifier = Modifier.size(26.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    fav.title.ifBlank { fav.url },
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldTheme.OnBackground,
                    maxLines = 1, // uma linha, corta com "..." (v0.25.0)
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    metaLine(fav, local),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!local) {
                IconButton(onClick = onDownload, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_download_outline),
                        contentDescription = stringResource(R.string.fav_download_desc),
                        tint = GoldTheme.Primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(R.drawable.ic_heart_fill),
                    contentDescription = stringResource(R.string.fav_remove_desc),
                    tint = GoldTheme.Primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun metaLine(fav: FavoritesStore.Fav, local: Boolean): String {
    if (local) return stringResource(R.string.fav_on_device)
    val parts = ArrayList<String>(2)
    fav.author?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
    formatDuration(fav.durationSec)?.let { parts.add(it) }
    return parts.joinToString("  ·  ")
}

/** Favorito LOCAL: o url guardado é o próprio arquivo, não um link. */
private fun isLocal(fav: FavoritesStore.Fav): Boolean =
    fav.url.startsWith("content://") || fav.url.startsWith("file://")

/** Toca o arquivo do favorito local com o mesmo intent da Biblioteca. */
private fun playLocal(context: Context, fav: FavoritesStore.Fav) {
    val uri = Uri.parse(fav.url)
    try {
        val mime = context.contentResolver.getType(uri) ?: "*/*"
        context.startActivity(
            Intent(context, PlayerActivity::class.java)
                .setDataAndType(uri, mime)
                .putExtra(PlayerActivity.EXTRA_TITLE, fav.title.ifBlank { fav.url })
                .putExtra(PlayerActivity.EXTRA_IS_VIDEO, fav.isVideo)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    } catch (t: Throwable) {
        Toast.makeText(context, R.string.player_err, Toast.LENGTH_SHORT).show()
    }
}

/** 187s → "3:07"; 3905s → "1:05:05". Zero/inválido → nada. */
private fun formatDuration(sec: Long): String? {
    if (sec <= 0) return null
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) {
        String.format("%d:%02d:%02d", h, m, s)
    } else {
        String.format("%d:%02d", m, s)
    }
}
