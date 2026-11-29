package com.tunegrab.app.ui

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import com.tunegrab.app.FavoriteItem
import com.tunegrab.app.FavoritesStore
import com.tunegrab.app.PlayerActivity
import com.tunegrab.app.R
import com.tunegrab.app.theme.GoldTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun FavoritesScreen(
    onGoHome: () -> Unit,
    scope: CoroutineScope
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<FavoriteItem>>(emptyList()) }
    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) { FavoritesStore.list(context) }
    }

    if (items.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(96.dp).background(GoldTheme.PrimaryContainer, RoundedCornerShape(48.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_heart),
                    contentDescription = null,
                    tint = GoldTheme.OnPrimaryContainer,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.fav_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = GoldTheme.OnBackground
            )
            Spacer(Modifier.height(18.dp))
            FilledTonalButton(onClick = onGoHome) {
                Text(stringResource(R.string.dl_empty_cta))
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.fav_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldTheme.OnBackground
                )
            }
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.uri.toString() }) { item ->
                    FavoriteCard(
                        item = item,
                        onPlay = { playFavorite(context, item) },
                        onRemove = {
                            FavoritesStore.remove(context, item.uri)
                            items = items.filter { it.uri != item.uri }
                            Toast.makeText(context, R.string.fav_removed, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteCard(
    item: FavoriteItem,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().clickable { onPlay() }
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(if (item.isVideo) R.drawable.ic_movie else R.drawable.ic_music_note),
                contentDescription = null,
                tint = GoldTheme.Primary,
                modifier = Modifier.size(28.dp)
            )
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldTheme.OnBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (item.isVideo) "Vídeo" else "Áudio",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.fav_removed),
                    tint = GoldTheme.OnSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun playFavorite(context: Context, item: FavoriteItem) {
    try {
        context.startActivity(
            Intent(context, PlayerActivity::class.java)
                .setDataAndType(item.uri, item.mime.ifBlank { "*/*" })
                .putExtra(PlayerActivity.EXTRA_TITLE, item.name)
                .putExtra(PlayerActivity.EXTRA_IS_VIDEO, item.isVideo)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    } catch (t: Throwable) {
        Toast.makeText(context, R.string.player_err, Toast.LENGTH_SHORT).show()
    }
}
