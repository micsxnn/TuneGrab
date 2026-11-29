package com.tunegrab.app.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.tunegrab.app.BuildConfig
import com.tunegrab.app.FormatPrefs
import com.tunegrab.app.MainActivity
import com.tunegrab.app.OnboardingActivity
import com.tunegrab.app.R
import com.tunegrab.app.YtCookies
import com.tunegrab.app.download.SaveLocation
import com.tunegrab.app.playback.PlaybackService
import com.tunegrab.app.theme.GoldTheme
import com.tunegrab.app.update.UpdateChecker
import kotlinx.coroutines.launch

private const val P_DOWNLOADS = 0
private const val P_AUDIO = 1
private const val P_VIDEO = 2
private const val P_PLAYER = 3
private const val P_YOUTUBE = 4
private const val P_HELP = 5
private const val P_UPDATE = 6
private const val P_ABOUT = 7

/**
 * Configurações em Compose: lista de pastas + página de cada assunto.
 * Escolher é tocar e salva na hora, igual ao comportamento original.
 */
@Composable
fun SettingsScreen(refreshKey: Int = 0, onOpenTab: (Int) -> Unit) {
    var page by remember { mutableStateOf<Int?>(null) }

    if (page == null) {
        SettingsRoot(onOpen = { page = it })
    } else {
        Column(Modifier.fillMaxSize()) {
            DetailHeader(
                title = stringResource(
                    when (page) {
                        P_DOWNLOADS -> R.string.set_cat_downloads
                        P_AUDIO -> R.string.set_cat_audio
                        P_VIDEO -> R.string.set_cat_video
                        P_PLAYER -> R.string.set_cat_player
                        P_YOUTUBE -> R.string.set_cat_youtube
                        P_HELP -> R.string.set_cat_help
                        P_UPDATE -> R.string.set_cat_update
                        else -> R.string.set_cat_about
                    }
                ),
                onBack = { page = null }
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
            ) {
                when (page) {
                    P_DOWNLOADS -> PageDownloads()
                    P_AUDIO -> PageAudio()
                    P_VIDEO -> PageVideo()
                    P_PLAYER -> PagePlayer()
                    P_YOUTUBE -> PageYoutube(refreshKey = refreshKey, onOpenTab = onOpenTab)
                    P_HELP -> PageHelp()
                    P_UPDATE -> PageUpdate(onOpenTab = onOpenTab)
                    else -> PageAbout()
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DetailHeader(title: String, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painterResource(R.drawable.ic_back),
                contentDescription = stringResource(R.string.cancel),
                tint = GoldTheme.OnBackground
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = GoldTheme.OnBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsRoot(onOpen: (Int) -> Unit) {
    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.titleLarge,
                color = GoldTheme.OnBackground,
                modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 8.dp)
            )
        }
        item { CatRow(R.drawable.ic_folder, R.string.set_cat_downloads, R.string.set_sub_cat_downloads) { onOpen(P_DOWNLOADS) } }
        item { CatRow(R.drawable.ic_music_note, R.string.set_cat_audio, R.string.set_sub_cat_audio) { onOpen(P_AUDIO) } }
        item { CatRow(R.drawable.ic_movie, R.string.set_cat_video, R.string.set_sub_cat_video) { onOpen(P_VIDEO) } }
        item { CatRow(R.drawable.ic_equalizer, R.string.set_cat_player, R.string.set_sub_cat_player) { onOpen(P_PLAYER) } }
        item { AutoplayRow() }
        item { CatRow(R.drawable.ic_youtube, R.string.set_cat_youtube, R.string.set_sub_account_off) { onOpen(P_YOUTUBE) } }
        item { CatRow(R.drawable.ic_help, R.string.set_cat_help, R.string.set_sub_cat_help) { onOpen(P_HELP) } }
        item { CatRow(R.drawable.ic_update, R.string.set_cat_update, R.string.set_sub_cat_update) { onOpen(P_UPDATE) } }
        item { CatRow(R.drawable.ic_info, R.string.set_cat_about, R.string.set_sub_cat_about) { onOpen(P_ABOUT) } }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CatRow(iconRes: Int, titleRes: Int, subRes: Int, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = GoldTheme.Primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    stringResource(titleRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GoldTheme.OnBackground
                )
                Text(
                    stringResource(subRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant
                )
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = GoldTheme.OnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AutoplayRow() {
    val context = LocalContext.current
    var on by remember { mutableStateOf(FormatPrefs.autoplayDefault(context)) }
    var help by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { on = !on }
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_repeat),
                contentDescription = null,
                tint = GoldTheme.Primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    stringResource(R.string.set_row_autoplay),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GoldTheme.OnBackground
                )
                Text(
                    stringResource(R.string.set_sub_autoplay),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant
                )
            }
            IconButton(onClick = { help = true }, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(R.drawable.ic_help),
                    contentDescription = stringResource(R.string.set_autoplay_help),
                    tint = GoldTheme.OnSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Switch(
                checked = on,
                onCheckedChange = {
                    on = it
                    FormatPrefs.setAutoplayDefault(context, it)
                    PlaybackService.autoplayOverride = null
                }
            )
        }
    }

    if (help) {
        HelpDialog(
            title = R.string.set_autoplay_help_title,
            message = R.string.set_autoplay_help_msg,
            ok = R.string.set_autoplay_help_ok,
            onDismiss = { help = false }
        )
    }
}

@Composable
private fun SectionTitle(textRes: Int) {
    Text(
        stringResource(textRes),
        style = MaterialTheme.typography.titleSmall,
        color = GoldTheme.OnBackground,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun OptionRow(titleRes: Int, subRes: Int, checked: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(titleRes),
                style = MaterialTheme.typography.bodyLarge,
                color = GoldTheme.OnBackground
            )
            Text(
                stringResource(subRes),
                style = MaterialTheme.typography.bodySmall,
                color = GoldTheme.OnSurfaceVariant
            )
        }
        RadioButton(selected = checked, onClick = onClick)
    }
}

@Composable
private fun SwitchRow(titleRes: Int, subRes: Int, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChecked(!checked) }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(titleRes),
                style = MaterialTheme.typography.bodyLarge,
                color = GoldTheme.OnBackground
            )
            Text(
                stringResource(subRes),
                style = MaterialTheme.typography.bodySmall,
                color = GoldTheme.OnSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun HelpDialog(title: Int, message: Int, ok: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(message)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(ok)) }
        }
    )
}

@Composable
private fun PageDownloads() {
    val context = LocalContext.current
    var custom by remember { mutableStateOf(SaveLocation.customTree(context) != null) }
    var folderLabel by remember { mutableStateOf(SaveLocation.label(context)) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (t: Throwable) {
            // alguns provedores não dão permissão persistente — segue mesmo assim
        }
        SaveLocation.setCustomTree(context, uri)
        val name = try {
            DocumentFile.fromTreeUri(context, uri)?.name
        } catch (t: Throwable) {
            null
        }
        folderLabel = name
        custom = true
    }

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.settings_folder)
        Text(
            if (custom) {
                stringResource(
                    R.string.settings_folder_custom,
                    folderLabel ?: stringResource(R.string.lib_folder_unknown)
                )
            } else {
                stringResource(R.string.settings_folder_default)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = GoldTheme.OnSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = { picker.launch(null) }) {
            Text(stringResource(R.string.settings_folder_change))
        }
        if (custom) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = {
                SaveLocation.setCustomTree(context, null)
                custom = false
                folderLabel = null
            }) {
                Text(stringResource(R.string.settings_reset_folder))
            }
        }
        Spacer(Modifier.height(20.dp))
        var metered by remember { mutableStateOf(FormatPrefs.meteredWarningOn(context)) }
        SwitchRow(
            titleRes = R.string.set_row_metered,
            subRes = R.string.set_sub_metered,
            checked = metered,
            onChecked = {
                metered = it
                FormatPrefs.setMeteredWarningOn(context, it)
            }
        )
    }
}

/** Áudio: MP3 (320/256/192/128) e M4A (melhor/menor) como linhas de radio
 *  inline — toque escolhe e salva na hora, igual ao original. */
@Composable
private fun PageAudio() {
    val context = LocalContext.current
    var mp3 by remember { mutableStateOf(FormatPrefs.mp3DefaultBitrate(context)) }
    var m4a by remember { mutableStateOf(FormatPrefs.m4aPick(context)) }

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.set_row_mp3)
        OptionRow(R.string.q_mp3_320, R.string.q_sub_320, mp3 == 320) {
            mp3 = 320
            FormatPrefs.setMp3DefaultBitrate(context, 320)
        }
        OptionRow(R.string.q_mp3_256, R.string.q_sub_256, mp3 == 256) {
            mp3 = 256
            FormatPrefs.setMp3DefaultBitrate(context, 256)
        }
        OptionRow(R.string.q_mp3_192, R.string.q_sub_192, mp3 == 192) {
            mp3 = 192
            FormatPrefs.setMp3DefaultBitrate(context, 192)
        }
        OptionRow(R.string.q_mp3_128, R.string.q_sub_128, mp3 == 128) {
            mp3 = 128
            FormatPrefs.setMp3DefaultBitrate(context, 128)
        }

        SectionTitle(R.string.set_row_m4a)
        OptionRow(R.string.q_best, R.string.q_sub_best, m4a == FormatPrefs.PICK_BEST) {
            m4a = FormatPrefs.PICK_BEST
            FormatPrefs.setM4aPick(context, FormatPrefs.PICK_BEST)
        }
        OptionRow(R.string.q_smallest, R.string.q_sub_small, m4a == FormatPrefs.PICK_SMALL) {
            m4a = FormatPrefs.PICK_SMALL
            FormatPrefs.setM4aPick(context, FormatPrefs.PICK_SMALL)
        }
    }
}

/** Vídeo: escada completa 4K→360p como linhas de radio inline. */
@Composable
private fun PageVideo() {
    val context = LocalContext.current
    var height by remember { mutableStateOf(FormatPrefs.videoDefaultHeight(context)) }

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.set_row_video)
        OptionRow(R.string.q_video_2160, R.string.v_sub_2160, height == 2160) {
            height = 2160
            FormatPrefs.setVideoDefaultHeight(context, 2160)
        }
        OptionRow(R.string.q_video_1440, R.string.v_sub_1440, height == 1440) {
            height = 1440
            FormatPrefs.setVideoDefaultHeight(context, 1440)
        }
        OptionRow(R.string.q_video_1080, R.string.v_sub_1080, height == 1080) {
            height = 1080
            FormatPrefs.setVideoDefaultHeight(context, 1080)
        }
        OptionRow(R.string.q_video_720, R.string.v_sub_720, height == 720) {
            height = 720
            FormatPrefs.setVideoDefaultHeight(context, 720)
        }
        OptionRow(R.string.q_video_480, R.string.v_sub_480, height == 480) {
            height = 480
            FormatPrefs.setVideoDefaultHeight(context, 480)
        }
        OptionRow(R.string.q_video_360, R.string.v_sub_360, height == 360) {
            height = 360
            FormatPrefs.setVideoDefaultHeight(context, 360)
        }

        Text(
            stringResource(R.string.set_video_note),
            style = MaterialTheme.typography.bodySmall,
            color = GoldTheme.OnSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, start = 4.dp)
        )
    }
}

/** Player: barrinhas de áudio (visualizador real do player, sem permissão). */
@Composable
private fun PagePlayer() {
    val context = LocalContext.current
    var visualizer by remember { mutableStateOf(FormatPrefs.visualizerOn(context)) }

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.set_cat_player)
        SwitchRow(
            titleRes = R.string.set_row_visualizer,
            subRes = R.string.set_sub_visualizer,
            checked = visualizer,
            onChecked = {
                visualizer = it
                FormatPrefs.setVisualizerOn(context, it)
            }
        )
    }
}

/** YouTube: status da conta — o LOGIN é automático na aba YouTube
 *  (capturado pelo YoutubeFragment); daqui só se vê, abre a aba ou
 *  desconecta. O status pode ter mudado ao voltar da aba (login lá). */
@Composable
private fun PageYoutube(refreshKey: Int, onOpenTab: (Int) -> Unit) {
    val context = LocalContext.current
    // re-lê o status quando a aba volta a aparecer (refreshKey sobe no
    // onResume do fragment — login acontece na aba YouTube)
    var hasAccount by remember(refreshKey) { mutableStateOf(YtCookies.has(context)) }
    var showManage by remember { mutableStateOf(false) }

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.set_cat_youtube)

        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    if (hasAccount) {
                        showManage = true
                    } else {
                        Toast.makeText(context, R.string.acc_hint, Toast.LENGTH_LONG).show()
                        onOpenTab(R.id.navYouTube)
                    }
                }
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_youtube),
                contentDescription = null,
                tint = GoldTheme.Primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    stringResource(R.string.set_row_account),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GoldTheme.OnBackground
                )
                Text(
                    stringResource(
                        if (hasAccount) R.string.set_sub_account_on else R.string.set_sub_account_off
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant
                )
            }
        }

        if (!hasAccount) {
            Text(
                stringResource(R.string.acc_hint),
                style = MaterialTheme.typography.bodySmall,
                color = GoldTheme.OnSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp)
            )
        }
    }

    if (showManage) {
        AlertDialog(
            onDismissRequest = { showManage = false },
            title = { Text(stringResource(R.string.acc_dialog_title)) },
            text = { Text(stringResource(R.string.acc_dialog_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    showManage = false
                    onOpenTab(R.id.navYouTube)
                }) { Text(stringResource(R.string.acc_open_tab)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showManage = false
                    YtCookies.clear(context)
                    hasAccount = false
                    Toast.makeText(context, R.string.acc_toast_off, Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.acc_disconnect)) }
            }
        )
    }
}

/** Ajuda: reabre o MESMO tutorial da primeira abertura. */
@Composable
private fun PageHelp() {
    val context = LocalContext.current

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.set_cat_help)
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    context.startActivity(
                        Intent(context, OnboardingActivity::class.java)
                            .putExtra(OnboardingActivity.EXTRA_FROM_SETTINGS, true)
                    )
                }
                .padding(vertical = 14.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.settings_tutorial_btn),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GoldTheme.OnBackground
                )
                Text(
                    stringResource(R.string.settings_tutorial_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant
                )
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = GoldTheme.OnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Atualização: consulta manual (force = true, pula o throttle). Achou
 *  versão nova? Leva pro INÍCIO, onde o card de instalação vive. */
@Composable
private fun PageUpdate(onOpenTab: (Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusRes by remember { mutableStateOf<Int?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.set_cat_update)

        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !checking) {
                    checking = true
                    statusRes = R.string.update_checking
                    statusText = null
                    scope.launch {
                        val info = UpdateChecker.check(context, force = true)
                        if (info != null) {
                            statusText = context.getString(R.string.update_available, info.version)
                            onOpenTab(R.id.navHome)
                        } else {
                            statusText = context.getString(R.string.update_uptodate, BuildConfig.VERSION_NAME)
                        }
                        checking = false
                    }
                }
                .padding(vertical = 14.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_refresh),
                contentDescription = null,
                tint = GoldTheme.Primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    stringResource(R.string.update_check_btn),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GoldTheme.OnBackground
                )
                Text(
                    stringResource(R.string.set_sub_update),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant
                )
            }
        }

        val inlineStatus = statusText
        val resStatus = statusRes
        when {
            inlineStatus != null -> Text(
                inlineStatus,
                style = MaterialTheme.typography.bodyMedium,
                color = GoldTheme.OnSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
            resStatus != null -> Text(
                stringResource(resStatus),
                style = MaterialTheme.typography.bodyMedium,
                color = GoldTheme.OnSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/** Sobre: versão + assinatura + motores. Sem link externo. */
@Composable
private fun PageAbout() {
    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionTitle(R.string.set_cat_about)

        Text(
            stringResource(R.string.about_version_fmt, BuildConfig.VERSION_NAME) +
                "  ·  " + stringResource(R.string.about_made_by),
            style = MaterialTheme.typography.bodyLarge,
            color = GoldTheme.OnBackground,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        )
        Text(
            stringResource(R.string.about_engines),
            style = MaterialTheme.typography.bodySmall,
            color = GoldTheme.OnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}