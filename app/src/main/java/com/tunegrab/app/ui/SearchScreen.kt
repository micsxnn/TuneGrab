package com.tunegrab.app.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.tunegrab.app.R
import com.tunegrab.app.search.ProcessedSearchResult
import com.tunegrab.app.search.SearchViewModel
import com.tunegrab.app.search.formatDuration
import com.tunegrab.app.theme.GoldTheme
import com.tunegrab.app.ui.motion.MotionItem

/**
 * Aba de Busca em Compose Material 3: pesquisa no YouTube via
 * [SearchViewModel] (NewPipeExtractor + yt-dlp fallback) e envia o resultado
 * escolhido para o fluxo de download da aba Início.
 */
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onDownload: (ProcessedSearchResult) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val uiState by viewModel.uiState.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    var query by rememberSaveable { mutableStateOf(uiState.query) }

    fun submitSearch() {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            Toast.makeText(context, R.string.search_empty_query, Toast.LENGTH_SHORT).show()
            return
        }
        if (trimmed.length < 2) {
            Toast.makeText(context, R.string.search_min_length, Toast.LENGTH_SHORT).show()
            return
        }
        focusManager.clearFocus()
        keyboard?.hide()
        viewModel.search(trimmed)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    stringResource(R.string.search_hint),
                    color = GoldTheme.OnSurfaceVariant
                )
            },
            singleLine = true,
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
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        query = ""
                        viewModel.clearSearch()
                    }) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.lib_search_clear),
                            tint = GoldTheme.OnSurfaceVariant
                        )
                    }
                } else {
                    IconButton(onClick = { submitSearch() }) {
                        Icon(
                            painterResource(R.drawable.ic_search),
                            contentDescription = stringResource(R.string.btn_search),
                            tint = GoldTheme.Primary
                        )
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        val isRetry = uiState.error != null && !uiState.isSearching
        Button(
            onClick = {
                if (isRetry) {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    viewModel.retrySearch()
                } else {
                    submitSearch()
                }
            },
            enabled = !uiState.isSearching,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GoldTheme.Primary,
                contentColor = GoldTheme.OnPrimary,
                disabledContainerColor = GoldTheme.Stroke,
                disabledContentColor = GoldTheme.OnSurfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = stringResource(if (isRetry) R.string.btn_retry else R.string.btn_search),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        when {
            uiState.isSearching -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = GoldTheme.Primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.status_searching),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldTheme.OnSurfaceVariant
                    )
                }
            }

            uiState.error != null && results.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .background(GoldTheme.PrimaryContainer, RoundedCornerShape(42.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_error),
                            contentDescription = null,
                            tint = GoldTheme.Danger,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = uiState.error ?: stringResource(R.string.search_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldTheme.OnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            results.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .background(GoldTheme.PrimaryContainer, RoundedCornerShape(44.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = GoldTheme.OnPrimaryContainer,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.search_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldTheme.OnBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.search_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldTheme.OnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.search_results_count, results.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(results, key = { _, result -> result.videoId }) { index, item ->
                        MotionItem(index) {
                            SearchResultCard(
                                item = item,
                                onClick = { onDownload(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    item: ProcessedSearchResult,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, key1 = item.thumbnailUrl) {
        val url = item.thumbnailUrl
        if (url.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = try {
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()
            val result = Coil.imageLoader(context).execute(request)
            (result as? SuccessResult)?.drawable?.toBitmap()?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldTheme.Stroke),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GoldTheme.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = stringResource(R.string.search_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painterResource(R.drawable.ic_music_note),
                        contentDescription = stringResource(R.string.search_thumbnail),
                        tint = GoldTheme.OnPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = GoldTheme.OnBackground,
                    maxLines = 1, // uma linha, corta com "..." (v0.25.0)
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.channel,
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldTheme.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val dur = formatDuration(item.durationSec)
                if (dur.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dur,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldTheme.OnSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onClick,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_download),
                    contentDescription = stringResource(R.string.btn_download),
                    tint = GoldTheme.Primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
