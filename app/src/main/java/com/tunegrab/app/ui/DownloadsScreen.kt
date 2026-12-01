package com.tunegrab.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tunegrab.app.PlayerActivity
import com.tunegrab.app.R
import com.tunegrab.app.download.DownloadBus
import com.tunegrab.app.download.DownloadService
import com.tunegrab.app.theme.GoldTheme
import com.tunegrab.app.ui.media.VideoThumb
import com.tunegrab.app.ui.media.VideoThumbs
import com.tunegrab.app.ui.motion.MotionItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val KIND_ALL = 0
private const val KIND_AUDIO = 1
private const val KIND_VIDEO = 2

/** Central de Downloads em Compose M3 Expressive. Espelha DownloadBus; os
 *  botões continuam mandando os mesmos intents de controle pro service. */
@Composable
fun DownloadsScreen(
    onGoHome: () -> Unit,
    scope: CoroutineScope
) {
    val context = LocalContext.current
    val items by DownloadBus.items.collectAsState()
    var filter by remember { mutableStateOf(KIND_ALL) }

    val shown = items.filter { matchesFilter(it, filter) }
    val canClear = items.any {
        it.state != DownloadBus.State.RUNNING && it.state != DownloadBus.State.PAUSED
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 16.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.dl_title),
                style = MaterialTheme.typography.titleLarge,
                color = GoldTheme.OnBackground,
                modifier = Modifier.weight(1f)
            )
            if (canClear) {
                FilledTonalButton(onClick = {
                    android.app.AlertDialog.Builder(context)
                        .setTitle(R.string.dl_clear_title)
                        .setMessage(R.string.dl_clear_msg)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.dl_clear_yes) { _, _ ->
                            DownloadBus.clearFinished()
                            Toast.makeText(context, R.string.dl_clear_done_list, Toast.LENGTH_SHORT).show()
                        }
                        .show()
                }) { Text(stringResource(R.string.dl_clear)) }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filter == KIND_ALL,
                onClick = { filter = KIND_ALL },
                label = { Text(stringResource(R.string.dl_filter_all)) }
            )
            FilterChip(
                selected = filter == KIND_AUDIO,
                onClick = { filter = KIND_AUDIO },
                label = { Text(stringResource(R.string.dl_filter_audio)) }
            )
            FilterChip(
                selected = filter == KIND_VIDEO,
                onClick = { filter = KIND_VIDEO },
                label = { Text(stringResource(R.string.dl_filter_video)) }
            )
        }

        if (shown.isEmpty()) {
            EmptyDownloads(
                hasAnyDownload = items.isNotEmpty(),
                onGoHome = onGoHome,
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
                itemsIndexed(shown, key = { _, entry -> entry.fileName }) { index, item ->
                    MotionItem(index) {
                    DownloadCard(
                        item = item,
                        onPause = { sendControl(context, DownloadService.controlIntent(context, DownloadService.ACTION_PAUSE)) },
                        onResume = { sendControl(context, DownloadService.resumeIntent(context)) },
                        onCancel = {
                            sendControl(
                                context,
                                DownloadService.controlIntent(context, DownloadService.ACTION_CANCEL, item.fileName)
                            )
                        },
                        onPlay = { playFinished(context, scope, item) },
                        onShare = { shareFinished(context, scope, item) },
                        onDelete = { deleteFinished(context, scope, item) },
                        onCopyError = { copyError(context, item.detail) }
                    )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDownloads(
    hasAnyDownload: Boolean,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                painterResource(R.drawable.ic_download_outline),
                contentDescription = null,
                tint = GoldTheme.OnPrimaryContainer,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(
                if (hasAnyDownload) R.string.dl_empty_filter_title else R.string.dl_empty_title
            ),
            style = MaterialTheme.typography.titleMedium,
            color = GoldTheme.OnBackground
        )
        Text(
            stringResource(
                if (hasAnyDownload) R.string.dl_empty_filter_sub else R.string.dl_empty_sub
            ),
            style = MaterialTheme.typography.bodySmall,
            color = GoldTheme.OnSurfaceVariant
        )
        if (!hasAnyDownload) {
            Spacer(Modifier.height(18.dp))
            FilledTonalButton(onClick = onGoHome) {
                Text(stringResource(R.string.dl_empty_cta))
            }
        }
    }
}

@Composable
private fun DownloadCard(
    item: DownloadBus.Item,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCopyError: () -> Unit
) {
    val context = LocalContext.current
    val running = item.state == DownloadBus.State.RUNNING
    val isQueued = item.fileName != DownloadBus.activeFileName
    val iconTint = when (item.state) {
        DownloadBus.State.DONE -> GoldTheme.Success
        DownloadBus.State.FAILED -> GoldTheme.Danger
        else -> GoldTheme.Primary
    }
    val icon = when (item.state) {
        DownloadBus.State.DONE -> R.drawable.ic_check
        DownloadBus.State.FAILED -> R.drawable.ic_error
        DownloadBus.State.PAUSED -> R.drawable.ic_pause
        DownloadBus.State.CANCELLED -> R.drawable.ic_close
        else -> R.drawable.ic_download
    }
    val phase = when (item.state) {
        DownloadBus.State.RUNNING -> when {
            item.phase.isNotBlank() -> item.phase
            isQueued -> context.getString(R.string.dl_queued)
            else -> context.getString(R.string.dl_preparing)
        }
        DownloadBus.State.PAUSED -> context.getString(R.string.dl_state_paused)
        DownloadBus.State.DONE -> context.getString(R.string.dl_state_done)
        DownloadBus.State.FAILED -> if (item.detail.isNullOrBlank()) {
            context.getString(R.string.dl_state_failed)
        } else {
            context.getString(R.string.dl_state_failed_reason, item.detail)
        }
        DownloadBus.State.CANCELLED -> context.getString(R.string.dl_state_cancelled)
    }

    // MINIATURA (v0.25.0): quando o vídeo já foi salvo, procura o arquivo
    // pelo nome e mostra o primeiro quadro. Fora do estado DONE (ou se for
    // áudio) fica null e o card segue com o ícone de estado.
    val thumbUri by produceState<Uri?>(null, item.fileName, item.state) {
        value = if (item.state == DownloadBus.State.DONE) {
            withContext(Dispatchers.IO) {
                LibraryFiles.findByFileName(context, item.fileName)
                    ?.takeIf { it.isVideoKind }
                    ?.let { VideoThumbs.uriOf(it) }
            }
        } else {
            null
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = GoldTheme.Surface
        ),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (thumbUri != null) {
                    VideoThumb(
                        uri = thumbUri,
                        modifier = Modifier.size(width = 40.dp, height = 24.dp)
                    )
                } else {
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldTheme.OnBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        phase,
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldTheme.OnSurfaceVariant,
                        maxLines = if (item.state == DownloadBus.State.FAILED) 4 else Int.MAX_VALUE
                    )
                }
                if (running || item.state == DownloadBus.State.PAUSED) {
                    Text(
                        context.getString(
                            if (item.speed != null) R.string.dl_running_pct_speed else R.string.dl_running_pct,
                            item.percent,
                            item.speed ?: ""
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldTheme.Primary
                    )
                }
                if (running && !isQueued) {
                    SmallAction(R.drawable.ic_pause, R.string.notif_action_pause, onPause, GoldTheme.Primary)
                }
                if (item.state == DownloadBus.State.PAUSED) {
                    SmallAction(R.drawable.ic_play, R.string.notif_action_resume, onResume, GoldTheme.Primary)
                }
                if (item.state == DownloadBus.State.DONE) {
                    SmallAction(R.drawable.ic_play, R.string.player_play, onPlay, GoldTheme.Primary)
                }
                if (item.state == DownloadBus.State.DONE) {
                    SmallAction(R.drawable.ic_share, R.string.cd_share, onShare, GoldTheme.Primary)
                    SmallAction(R.drawable.ic_delete, R.string.lib_delete, onDelete, GoldTheme.Danger)
                }
                if (running || item.state == DownloadBus.State.PAUSED) {
                    SmallAction(R.drawable.ic_close, R.string.notif_action_cancel, onCancel, GoldTheme.Danger)
                }
                if (item.state == DownloadBus.State.FAILED && !item.detail.isNullOrBlank()) {
                    SmallAction(R.drawable.ic_copy, R.string.cd_copy, onCopyError, GoldTheme.OnSurfaceVariant)
                }
            }
            if (running) {
                Spacer(Modifier.height(8.dp))
                if (item.indeterminate) {
                    LinearProgressIndicator(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = GoldTheme.Primary,
                        trackColor = GoldTheme.Stroke
                    )
                } else {
                    LinearProgressIndicator(
                        progress = item.percent / 100f,
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = if (item.phase == context.getString(R.string.notif_phase_convert) ||
                            item.phase == context.getString(R.string.notif_phase_save)
                        ) GoldTheme.Success else GoldTheme.Primary,
                        trackColor = GoldTheme.Stroke
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallAction(
    @androidx.annotation.DrawableRes iconRes: Int,
    labelRes: Int,
    onClick: () -> Unit,
    tint: Color
) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            painterResource(iconRes),
            contentDescription = stringResource(labelRes),
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun sendControl(context: Context, intent: Intent) {
    if (Build.VERSION.SDK_INT >= 26) {
        ContextCompat.startForegroundService(context, intent)
    } else {
        context.startService(intent)
    }
}

private fun kindOf(item: DownloadBus.Item): Int =
    when (item.fileName.substringAfterLast('.', "").lowercase()) {
        "mp4", "mkv" -> KIND_VIDEO
        "mp3", "m4a", "opus", "ogg", "webm" -> KIND_AUDIO
        else -> -1
    }

private fun matchesFilter(item: DownloadBus.Item, filter: Int): Boolean = when (filter) {
    KIND_AUDIO -> kindOf(item) != KIND_VIDEO
    KIND_VIDEO -> kindOf(item) != KIND_AUDIO
    else -> true
}

private fun copyError(context: Context, detail: String?) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("TuneGrab", detail ?: ""))
    Toast.makeText(context, R.string.dl_error_copied, Toast.LENGTH_SHORT).show()
}

private fun shareFinished(context: Context, scope: CoroutineScope, item: DownloadBus.Item) {
    scope.launch {
        val entry = withContext(Dispatchers.IO) {
            LibraryFiles.findByFileName(context, item.fileName)
        }
        if (entry != null) LibraryFiles.share(context, entry)
        else Toast.makeText(context, R.string.dl_not_found, Toast.LENGTH_SHORT).show()
    }
}

private fun playFinished(context: Context, scope: CoroutineScope, item: DownloadBus.Item) {
    scope.launch {
        val entry = withContext(Dispatchers.IO) {
            LibraryFiles.findByFileName(context, item.fileName)
        }
        if (entry == null) {
            Toast.makeText(context, R.string.dl_not_found, Toast.LENGTH_SHORT).show()
            return@launch
        }
        val uri = LibraryFiles.shareableUri(context, entry)
        if (uri == Uri.EMPTY) {
            Toast.makeText(context, R.string.lib_err_open, Toast.LENGTH_SHORT).show()
            return@launch
        }
        try {
            context.startActivity(
                Intent(context, PlayerActivity::class.java)
                    .setDataAndType(uri, entry.mime.ifBlank { "*/*" })
                    .putExtra(PlayerActivity.EXTRA_TITLE, entry.name)
                    .putExtra(PlayerActivity.EXTRA_IS_VIDEO, entry.isVideoKind)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (t: Throwable) {
            Toast.makeText(context, R.string.player_err, Toast.LENGTH_SHORT).show()
        }
    }
}

private fun deleteFinished(context: Context, scope: CoroutineScope, item: DownloadBus.Item) {
    android.app.AlertDialog.Builder(context)
        .setTitle(R.string.lib_delete_title)
        .setMessage(context.getString(R.string.lib_delete_msg, item.fileName))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.lib_delete_yes) { _, _ ->
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val entry = LibraryFiles.findByFileName(context, item.fileName)
                    entry != null && LibraryFiles.delete(context, entry)
                }
                if (ok) {
                    DownloadBus.remove(item.fileName)
                    Toast.makeText(context, R.string.lib_deleted, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, R.string.lib_err_delete, Toast.LENGTH_SHORT).show()
                }
            }
        }
        .show()
}
