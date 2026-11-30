package com.tunegrab.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.tunegrab.app.BuildConfig
import com.tunegrab.app.R
import com.tunegrab.app.theme.GoldTheme
import com.tunegrab.app.update.UpdateChecker
import com.tunegrab.app.update.UpdateDownloadState
import com.tunegrab.app.update.UpdateInstaller

/**
 * Aba Início em Jetpack Compose Material 3: mantém a marca dourada
 * ([LedTextView] com fonte Aston Script), card de atualização no app,
 * campo de link com colar/limpar, botões Reproduzir e Baixar, progresso,
 * status e diálogos em Material 3.
 */
@Composable
fun HomeScreen(
    urlText: String,
    onUrlChange: (String) -> Unit,
    statusText: String,
    busy: Boolean,
    updateInfo: UpdateChecker.UpdateInfo?,
    updateDownloading: Boolean,
    updatePercent: Int,
    updateNotesDialogFor: UpdateChecker.UpdateInfo?,
    updateMeteredDialogFor: UpdateChecker.UpdateInfo?,
    showDownloadMeteredDialog: Boolean,
    onOpenSettings: () -> Unit,
    onPaste: () -> Unit,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onTapUpdateCard: (UpdateChecker.UpdateInfo) -> Unit,
    onDismissUpdateCard: (UpdateChecker.UpdateInfo) -> Unit,
    onDismissUpdateNotes: () -> Unit,
    onConfirmUpdateNotes: (UpdateChecker.UpdateInfo) -> Unit,
    onDismissUpdateMetered: () -> Unit,
    onConfirmUpdateMetered: (UpdateChecker.UpdateInfo) -> Unit,
    onDismissDownloadMetered: () -> Unit,
    onConfirmDownloadMetered: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AndroidView(
                    factory = { ctx ->
                        LedTextView(ctx).apply {
                            text = ctx.getString(R.string.home_led)
                            textSize = 30f
                            setTextColor(ContextCompat.getColor(ctx, R.color.primary))
                            ResourcesCompat.getFont(ctx, R.font.aston_script)?.let { typeface = it }
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.app_sub),
                    color = GoldTheme.OnSurfaceVariant,
                    fontSize = 13.sp
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.settings_title),
                    tint = GoldTheme.OnSurfaceVariant
                )
            }
        }

        if (updateInfo != null) {
            Spacer(Modifier.height(16.dp))
            val st = UpdateDownloadState
            val isDownloadingNow = updateDownloading || (st.isCurrent(updateInfo) && st.downloading)
            val pct = if (st.isCurrent(updateInfo)) maxOf(updatePercent, st.percent) else updatePercent
            val ready = !isDownloadingNow && UpdateInstaller.isReady(context, updateInfo)

            Card(
                colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldTheme.Stroke),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onTapUpdateCard(updateInfo) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_download),
                            contentDescription = null,
                            tint = GoldTheme.Primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = stringResource(R.string.upd_available, updateInfo.version),
                            color = GoldTheme.OnBackground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        )
                        if (!isDownloadingNow) {
                            IconButton(
                                onClick = { onDismissUpdateCard(updateInfo) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.cd_close_update),
                                    tint = GoldTheme.OnSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            isDownloadingNow -> stringResource(R.string.upd_downloading, pct)
                            ready -> stringResource(R.string.upd_tap_install)
                            else -> stringResource(R.string.upd_tap_see)
                        },
                        color = GoldTheme.OnSurfaceVariant,
                        fontSize = 12.sp
                    )
                    if (isDownloadingNow) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = (pct.coerceIn(0, 100)) / 100f,
                            modifier = Modifier.fillMaxWidth(),
                            color = GoldTheme.Primary,
                            trackColor = GoldTheme.Stroke
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = urlText,
            onValueChange = onUrlChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    stringResource(R.string.hint_url),
                    color = GoldTheme.OnSurfaceVariant
                )
            },
            maxLines = 3,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldTheme.Primary,
                unfocusedBorderColor = GoldTheme.Stroke,
                focusedContainerColor = GoldTheme.Surface,
                unfocusedContainerColor = GoldTheme.Surface,
                focusedTextColor = GoldTheme.OnBackground,
                unfocusedTextColor = GoldTheme.OnBackground,
                cursorColor = GoldTheme.Primary
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    onDownload()
                }
            ),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (urlText.isNotEmpty()) {
                        IconButton(onClick = { onUrlChange("") }) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.lib_search_clear),
                                tint = GoldTheme.OnSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onPaste) {
                        Icon(
                            painterResource(R.drawable.ic_paste),
                            contentDescription = stringResource(R.string.cd_paste),
                            tint = GoldTheme.Primary
                        )
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    onPlay()
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = GoldTheme.PrimaryContainer,
                    contentColor = GoldTheme.OnPrimaryContainer,
                    disabledContainerColor = GoldTheme.Stroke,
                    disabledContentColor = GoldTheme.OnSurfaceVariant
                ),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_play),
                    contentDescription = stringResource(R.string.cd_play),
                    modifier = Modifier.size(24.dp)
                )
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    onDownload()
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldTheme.Primary,
                    contentColor = GoldTheme.OnPrimary,
                    disabledContainerColor = GoldTheme.Stroke,
                    disabledContentColor = GoldTheme.OnSurfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_download),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_download),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (busy) {
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = GoldTheme.Primary,
                trackColor = GoldTheme.Stroke
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = statusText,
            color = GoldTheme.OnSurfaceVariant,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.tos_note),
            color = GoldTheme.OnSurfaceVariant,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(22.dp))
        val madeBy = stringResource(R.string.splash_made_by)
        val authorName = stringResource(R.string.splash_name)
        val footerText = buildAnnotatedString {
            append("v")
            append(BuildConfig.VERSION_NAME)
            append("  ·  ")
            append(madeBy)
            append(" ")
            withStyle(SpanStyle(color = GoldTheme.Primary, fontWeight = FontWeight.Bold)) {
                append(authorName)
            }
        }
        Text(
            text = footerText,
            color = GoldTheme.OnSurfaceVariant,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (updateNotesDialogFor != null) {
        val clean = UpdateChecker.cleanNotes(updateNotesDialogFor.notes)
            .ifBlank { stringResource(R.string.upd_no_notes) }
        AlertDialog(
            onDismissRequest = onDismissUpdateNotes,
            containerColor = GoldTheme.Surface,
            title = { Text(stringResource(R.string.upd_what_title), color = GoldTheme.OnBackground) },
            text = { Text(clean, color = GoldTheme.OnSurfaceVariant) },
            dismissButton = {
                TextButton(onClick = onDismissUpdateNotes) {
                    Text(stringResource(R.string.upd_what_later), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { onConfirmUpdateNotes(updateNotesDialogFor) }) {
                    Text(stringResource(R.string.upd_cta_update), color = GoldTheme.Primary)
                }
            }
        )
    }

    if (updateMeteredDialogFor != null) {
        AlertDialog(
            onDismissRequest = onDismissUpdateMetered,
            containerColor = GoldTheme.Surface,
            title = { Text(stringResource(R.string.upd_metered_title), color = GoldTheme.OnBackground) },
            text = {
                Text(
                    stringResource(
                        R.string.upd_metered_msg,
                        UpdateInstaller.formatSize(context, updateMeteredDialogFor.apkSize)
                    ),
                    color = GoldTheme.OnSurfaceVariant
                )
            },
            dismissButton = {
                TextButton(onClick = onDismissUpdateMetered) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { onConfirmUpdateMetered(updateMeteredDialogFor) }) {
                    Text(stringResource(R.string.upd_metered_yes), color = GoldTheme.Primary)
                }
            }
        )
    }

    if (showDownloadMeteredDialog) {
        AlertDialog(
            onDismissRequest = onDismissDownloadMetered,
            containerColor = GoldTheme.Surface,
            title = { Text(stringResource(R.string.dl_metered_title), color = GoldTheme.OnBackground) },
            text = { Text(stringResource(R.string.dl_metered_msg), color = GoldTheme.OnSurfaceVariant) },
            dismissButton = {
                TextButton(onClick = onDismissDownloadMetered) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmDownloadMetered) {
                    Text(stringResource(R.string.dl_metered_yes), color = GoldTheme.Primary)
                }
            }
        )
    }
}
