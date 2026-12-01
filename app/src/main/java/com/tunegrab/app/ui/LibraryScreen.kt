package com.tunegrab.app.ui

import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tunegrab.app.FavoritesStore
import com.tunegrab.app.R
import com.tunegrab.app.theme.GoldTheme
import com.tunegrab.app.ui.media.VideoThumb
import com.tunegrab.app.ui.media.VideoThumbs
import com.tunegrab.app.ui.motion.MotionItem

/** Linha da lista da Biblioteca. */
sealed class LibRow {
    data class Section(
        val title: String,
        val count: Int,
        val own: Boolean,
        val folders: Boolean = false
    ) : LibRow()

    data class File(
        val entry: LibraryEntry,
        val location: String? = null
    ) : LibRow()

    data class Folder(val folder: LibraryFolders.LibFolder) : LibRow()

    data class Up(val parentLabel: String) : LibRow()

    data class Note(val text: String) : LibRow()
}

sealed class MovePick {
    data class Files(val entries: List<LibraryEntry>) : MovePick()
    data class Folder(val key: String) : MovePick()
}

internal fun libEntryKey(e: LibraryEntry): String = "${e.name}\u0000${e.size}"

@Composable
fun LibraryScreen(
    rows: List<LibRow>,
    crumbsText: String,
    currentFolder: String,
    query: String,
    showVideos: Boolean,
    audioCount: Int,
    videoCount: Int,
    hasMediaPermission: Boolean,
    selectionMode: Boolean,
    selectedKeys: Set<String>,
    visibleFileCount: Int,
    movePick: MovePick?,
    moveBlocked: Boolean,
    showNewFolderDialog: Boolean,
    renameFolderTarget: LibraryFolders.LibFolder?,
    folderOptionsTarget: LibraryFolders.LibFolder?,
    deleteFolderTarget: LibraryFolders.LibFolder?,
    deleteFolderInsideCount: Int,
    deleteFileTarget: LibraryEntry?,
    showDeleteSelectedDialog: Boolean,
    selectedCountForDelete: Int,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (Boolean) -> Unit,
    onEnterFolder: (LibRow.Folder) -> Unit,
    onGoUp: () -> Unit,
    onFolderOptions: (LibRow.Folder) -> Unit,
    onMoveFolderStart: (LibraryFolders.LibFolder) -> Unit,
    onOpenNewFolder: () -> Unit,
    onDismissNewFolder: () -> Unit,
    onConfirmNewFolder: (String) -> Unit,
    onOpenRenameFolder: (LibraryFolders.LibFolder) -> Unit,
    onDismissRenameFolder: () -> Unit,
    onConfirmRenameFolder: (LibraryFolders.LibFolder, String) -> Unit,
    onDismissFolderOptions: () -> Unit,
    onOpenDeleteFolder: (LibraryFolders.LibFolder) -> Unit,
    onDismissDeleteFolder: () -> Unit,
    onConfirmDeleteFolder: (LibraryFolders.LibFolder) -> Unit,
    onPlay: (LibraryEntry) -> Unit,
    onOpen: (LibraryEntry) -> Unit,
    onShare: (LibraryEntry) -> Unit,
    onMoveFileStart: (LibraryEntry) -> Unit,
    onRequestDeleteFile: (LibraryEntry) -> Unit,
    onDismissDeleteFile: () -> Unit,
    onConfirmDeleteFile: (LibraryEntry) -> Unit,
    onEnterSelection: (LibraryEntry) -> Unit,
    onToggleSelection: (LibraryEntry) -> Unit,
    onExitSelection: () -> Unit,
    onSelectAllVisible: () -> Unit,
    onMoveSelectedStart: () -> Unit,
    onRequestDeleteSelected: () -> Unit,
    onDismissDeleteSelected: () -> Unit,
    onConfirmDeleteSelected: () -> Unit,
    onCancelMovePick: () -> Unit,
    onConfirmMoveHere: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(currentFolder) {
        listState.scrollToItem(0)
    }

    BackHandler(enabled = movePick != null || selectionMode) {
        if (movePick != null) {
            onCancelMovePick()
        } else if (selectionMode) {
            onExitSelection()
        }
    }

    val pickMode = movePick != null

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectionMode && !pickMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExitSelection, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.cd_sel_close),
                        tint = GoldTheme.OnSurfaceVariant
                    )
                }
                Text(
                    text = pluralStringResource(
                        R.plurals.lib_sel_count,
                        selectedKeys.size,
                        selectedKeys.size
                    ),
                    color = GoldTheme.OnBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp)
                )
                if (visibleFileCount > selectedKeys.size) {
                    TextButton(onClick = onSelectAllVisible) {
                        Text(
                            text = stringResource(R.string.lib_sel_all),
                            color = GoldTheme.Primary
                        )
                    }
                }
                IconButton(onClick = onMoveSelectedStart, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_folder),
                        contentDescription = stringResource(R.string.cd_move_sel),
                        tint = GoldTheme.Primary
                    )
                }
                IconButton(onClick = onRequestDeleteSelected, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = GoldTheme.Danger
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 16.dp, end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.lib_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = GoldTheme.OnBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenNewFolder, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_folder_add),
                        contentDescription = stringResource(R.string.lib_new_folder),
                        tint = GoldTheme.Primary
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = GoldTheme.OnSurfaceVariant
                    )
                }
            }
        }

        Text(
            text = crumbsText,
            color = GoldTheme.OnSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp)
        )

        if (movePick != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 6.dp, end = 12.dp, bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.lib_move_to, crumbsText),
                        color = GoldTheme.Primary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCancelMovePick) {
                        Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                    }
                    Button(
                        onClick = onConfirmMoveHere,
                        enabled = !moveBlocked,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldTheme.Primary,
                            contentColor = GoldTheme.OnPrimary,
                            disabledContainerColor = GoldTheme.Stroke,
                            disabledContentColor = GoldTheme.OnSurfaceVariant
                        )
                    ) {
                        Text(stringResource(R.string.lib_move_here))
                    }
                }
                if (moveBlocked) {
                    Text(
                        text = stringResource(R.string.lib_move_blocked),
                        color = GoldTheme.Danger,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                placeholder = {
                    Text(
                        stringResource(R.string.lib_search_hint),
                        color = GoldTheme.OnSurfaceVariant,
                        fontSize = 14.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldTheme.Primary,
                    unfocusedBorderColor = GoldTheme.Stroke,
                    focusedContainerColor = GoldTheme.Surface,
                    unfocusedContainerColor = GoldTheme.Surface,
                    focusedTextColor = GoldTheme.OnBackground,
                    unfocusedTextColor = GoldTheme.OnBackground,
                    cursorColor = GoldTheme.Primary
                ),
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = GoldTheme.OnSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.lib_search_clear),
                                tint = GoldTheme.OnSurfaceVariant
                            )
                        }
                    }
                } else null
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showVideos,
                onClick = { if (showVideos) onSelectFilter(false) },
                label = {
                    Text(
                        stringResource(
                            R.string.lib_chip_count,
                            stringResource(R.string.lib_filter_audio),
                            audioCount
                        )
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldTheme.PrimaryContainer,
                    selectedLabelColor = GoldTheme.OnPrimaryContainer
                )
            )
            FilterChip(
                selected = showVideos,
                onClick = { if (!showVideos) onSelectFilter(true) },
                label = {
                    Text(
                        stringResource(
                            R.string.lib_chip_count,
                            stringResource(R.string.lib_filter_video),
                            videoCount
                        )
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldTheme.PrimaryContainer,
                    selectedLabelColor = GoldTheme.OnPrimaryContainer
                )
            )
        }

        if (!hasMediaPermission) {
            Card(
                colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GoldTheme.Stroke),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .clickable(onClick = onRequestPermission)
            ) {
                Text(
                    text = stringResource(R.string.lib_permission_banner),
                    color = GoldTheme.Primary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        val hasRows = if (query.isNotBlank()) {
            rows.any { it is LibRow.File || it is LibRow.Folder }
        } else {
            rows.any { it is LibRow.File || it is LibRow.Folder || it is LibRow.Up }
        }

        if (!hasRows) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                val emptyText = when {
                    query.isNotBlank() -> stringResource(R.string.lib_search_empty)
                    currentFolder.isNotBlank() -> stringResource(R.string.lib_empty_folder_view)
                    else -> stringResource(R.string.lib_empty_audio)
                }
                Text(
                    text = emptyText,
                    color = GoldTheme.OnSurfaceVariant,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp)
            ) {
                itemsIndexed(
                    items = rows,
                    key = { index, row -> "${row::class.simpleName}_$index" }
                ) { index, row ->
                    MotionItem(index) {
                    when (row) {
                        is LibRow.Section -> SectionRow(row)
                        is LibRow.Up -> UpRow(row.parentLabel, onClick = onGoUp)
                        is LibRow.Note -> NoteRow(row.text)
                        is LibRow.Folder -> FolderRow(
                            row = row,
                            pickMode = pickMode,
                            onEnter = { onEnterFolder(row) },
                            onLongOptions = { onFolderOptions(row) },
                            onMove = { onMoveFolderStart(row.folder) },
                            onRename = { onOpenRenameFolder(row.folder) },
                            onDelete = { onOpenDeleteFolder(row.folder) }
                        )
                        is LibRow.File -> {
                            val isSelected = selectionMode && libEntryKey(row.entry) in selectedKeys
                            FileRow(
                                row = row,
                                selectionMode = selectionMode,
                                isSelected = isSelected,
                                pickMode = pickMode,
                                onClick = {
                                    if (!pickMode) {
                                        if (selectionMode) onToggleSelection(row.entry)
                                        else onOpen(row.entry)
                                    }
                                },
                                onLongClick = {
                                    if (!pickMode) {
                                        if (selectionMode) onToggleSelection(row.entry)
                                        else onEnterSelection(row.entry)
                                    }
                                },
                                onPlay = { onPlay(row.entry) },
                                onMove = { onMoveFileStart(row.entry) },
                                onShare = { onShare(row.entry) },
                                onDelete = { onRequestDeleteFile(row.entry) }
                            )
                        }
                    }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onDismissNewFolder,
            containerColor = GoldTheme.Surface,
            title = { Text(stringResource(R.string.lib_new_folder_title), color = GoldTheme.OnBackground) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.lib_new_folder_msg),
                        color = GoldTheme.OnSurfaceVariant,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.lib_new_folder_hint)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldTheme.Primary,
                            unfocusedBorderColor = GoldTheme.Stroke,
                            focusedTextColor = GoldTheme.OnBackground,
                            unfocusedTextColor = GoldTheme.OnBackground,
                            cursorColor = GoldTheme.Primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissNewFolder) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { onConfirmNewFolder(folderName) }) {
                    Text(stringResource(R.string.lib_new_folder_ok), color = GoldTheme.Primary)
                }
            }
        )
    }

    if (renameFolderTarget != null) {
        var newName by remember(renameFolderTarget.key) { mutableStateOf(renameFolderTarget.name) }
        AlertDialog(
            onDismissRequest = onDismissRenameFolder,
            containerColor = GoldTheme.Surface,
            title = { Text(stringResource(R.string.lib_folder_rename_title), color = GoldTheme.OnBackground) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.lib_new_folder_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldTheme.Primary,
                        unfocusedBorderColor = GoldTheme.Stroke,
                        focusedTextColor = GoldTheme.OnBackground,
                        unfocusedTextColor = GoldTheme.OnBackground,
                        cursorColor = GoldTheme.Primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = onDismissRenameFolder) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { onConfirmRenameFolder(renameFolderTarget, newName) }) {
                    Text(stringResource(R.string.lib_folder_rename_ok), color = GoldTheme.Primary)
                }
            }
        )
    }

    if (folderOptionsTarget != null) {
        val label = if (folderOptionsTarget.name.isBlank()) {
            stringResource(R.string.lib_folder_blank)
        } else {
            folderOptionsTarget.name
        }
        AlertDialog(
            onDismissRequest = onDismissFolderOptions,
            containerColor = GoldTheme.Surface,
            title = { Text(label, color = GoldTheme.OnBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onDismissFolderOptions()
                            onMoveFolderStart(folderOptionsTarget)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.lib_folder_opt_move),
                            color = GoldTheme.OnBackground,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    TextButton(
                        onClick = {
                            onDismissFolderOptions()
                            onOpenRenameFolder(folderOptionsTarget)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.lib_folder_opt_rename),
                            color = GoldTheme.OnBackground,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    TextButton(
                        onClick = {
                            onDismissFolderOptions()
                            onOpenDeleteFolder(folderOptionsTarget)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.lib_folder_opt_delete),
                            color = GoldTheme.Danger,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissFolderOptions) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            }
        )
    }

    if (deleteFolderTarget != null) {
        val nome = if (deleteFolderTarget.name.isBlank()) {
            stringResource(R.string.lib_folder_blank)
        } else {
            deleteFolderTarget.name
        }
        val msg = if (deleteFolderInsideCount == 0) {
            stringResource(R.string.lib_folder_delete_empty, nome)
        } else {
            pluralStringResource(
                R.plurals.lib_folder_delete_items,
                deleteFolderInsideCount,
                nome,
                deleteFolderInsideCount
            )
        }
        AlertDialog(
            onDismissRequest = onDismissDeleteFolder,
            containerColor = GoldTheme.Surface,
            title = { Text(stringResource(R.string.lib_folder_delete_title), color = GoldTheme.OnBackground) },
            text = { Text(msg, color = GoldTheme.OnSurfaceVariant) },
            dismissButton = {
                TextButton(onClick = onDismissDeleteFolder) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { onConfirmDeleteFolder(deleteFolderTarget) }) {
                    Text(stringResource(R.string.lib_delete_yes), color = GoldTheme.Danger)
                }
            }
        )
    }

    if (deleteFileTarget != null) {
        AlertDialog(
            onDismissRequest = onDismissDeleteFile,
            containerColor = GoldTheme.Surface,
            title = { Text(stringResource(R.string.lib_delete_title), color = GoldTheme.OnBackground) },
            text = {
                Text(
                    stringResource(R.string.lib_delete_msg, deleteFileTarget.name),
                    color = GoldTheme.OnSurfaceVariant
                )
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteFile) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { onConfirmDeleteFile(deleteFileTarget) }) {
                    Text(stringResource(R.string.lib_delete_yes), color = GoldTheme.Danger)
                }
            }
        )
    }

    if (showDeleteSelectedDialog && selectedCountForDelete > 0) {
        AlertDialog(
            onDismissRequest = onDismissDeleteSelected,
            containerColor = GoldTheme.Surface,
            title = {
                Text(
                    pluralStringResource(
                        R.plurals.lib_sel_delete_title,
                        selectedCountForDelete,
                        selectedCountForDelete
                    ),
                    color = GoldTheme.OnBackground
                )
            },
            text = {
                Text(stringResource(R.string.lib_sel_delete_msg), color = GoldTheme.OnSurfaceVariant)
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteSelected) {
                    Text(stringResource(R.string.cancel), color = GoldTheme.OnSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteSelected) {
                    Text(stringResource(R.string.lib_delete_yes), color = GoldTheme.Danger)
                }
            }
        )
    }
}

@Composable
private fun SectionRow(row: LibRow.Section) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.title,
            color = if (row.own) GoldTheme.Primary else GoldTheme.OnSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = row.count.toString(),
            color = GoldTheme.OnSurfaceVariant,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun UpRow(parentLabel: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldTheme.Stroke),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_back),
                contentDescription = null,
                tint = GoldTheme.OnSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = parentLabel,
                    color = GoldTheme.OnBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.lib_up_meta),
                    color = GoldTheme.OnSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun NoteRow(text: String) {
    Text(
        text = text,
        color = GoldTheme.OnSurfaceVariant,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderRow(
    row: LibRow.Folder,
    pickMode: Boolean,
    onEnter: () -> Unit,
    onLongOptions: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val f = row.folder
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = GoldTheme.Surface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldTheme.Stroke),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .combinedClickable(
                onClick = onEnter,
                onLongClick = {
                    if (!pickMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongOptions()
                    }
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_folder),
                contentDescription = null,
                tint = GoldTheme.Primary,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = if (f.name.isBlank()) stringResource(R.string.lib_folder_blank) else f.name,
                    color = GoldTheme.OnBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val meta = when (f.items) {
                    0 -> stringResource(R.string.lib_folder_empty)
                    1 -> stringResource(R.string.lib_folder_items_one)
                    else -> stringResource(R.string.lib_folder_items, f.items)
                }
                Text(
                    text = meta,
                    color = GoldTheme.OnSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!pickMode) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_more_vert),
                            contentDescription = stringResource(R.string.lib_folder_more),
                            tint = GoldTheme.OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = GoldTheme.Surface
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.lib_folder_opt_move), color = GoldTheme.OnBackground) },
                            onClick = {
                                menuExpanded = false
                                onMove()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.lib_folder_opt_rename), color = GoldTheme.OnBackground) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.lib_folder_opt_delete), color = GoldTheme.Danger) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    row: LibRow.File,
    selectionMode: Boolean,
    isSelected: Boolean,
    pickMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val entry = row.entry
    var menuExpanded by remember { mutableStateOf(false) }

    val size = LibraryFiles.formatSize(context, entry.size)
    val whenTxt = DateUtils.getRelativeTimeSpanString(
        entry.modifiedMs,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS
    )
    val baseMeta = stringResource(R.string.lib_meta_line, size, whenTxt.toString())
    val fullMeta = row.location?.let { "$it · $baseMeta" } ?: baseMeta

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) GoldTheme.SelectedCard else GoldTheme.Surface
        ),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isSelected) GoldTheme.Primary else GoldTheme.Stroke),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (!pickMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (entry.isVideoKind) {
                // MINIATURA (v0.25.0, pedido do autor): quadro do próprio
                // vídeo no lugar do ícone — estilo YouTube. Sem quadro (arquivo
                // estranho, codec não suportado) volta o ícone de filme.
                VideoThumb(
                    uri = remember(entry) { VideoThumbs.uriOf(entry) },
                    modifier = Modifier.size(width = 56.dp, height = 32.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_movie),
                        contentDescription = null,
                        tint = GoldTheme.Secondary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                Icon(
                    painterResource(R.drawable.ic_music_note),
                    contentDescription = null,
                    tint = GoldTheme.Primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = entry.name,
                    color = GoldTheme.OnBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1, // nome em uma linha (v0.25.0)
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = fullMeta,
                    color = GoldTheme.OnSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectionMode && !pickMode) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) GoldTheme.Primary else GoldTheme.Surface)
                        .border(1.5.dp, if (isSelected) GoldTheme.Primary else GoldTheme.Outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = GoldTheme.OnPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            } else if (!pickMode) {
                IconButton(onClick = onPlay, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_play),
                        contentDescription = stringResource(R.string.player_play),
                        tint = GoldTheme.Primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_more_vert),
                            contentDescription = stringResource(R.string.lib_menu_desc),
                            tint = GoldTheme.OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = GoldTheme.Surface
                    ) {
                        val favUri = LibraryFiles.shareableUri(context, entry)
                        val favSaved = favUri != Uri.EMPTY && FavoritesStore.contains(context, favUri.toString())
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(if (favSaved) R.string.lib_menu_fav_remove else R.string.lib_menu_fav_add),
                                    color = GoldTheme.OnBackground
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                if (favUri != Uri.EMPTY) {
                                    if (favSaved) {
                                        FavoritesStore.remove(context, favUri.toString())
                                        Toast.makeText(context, R.string.fav_removed, Toast.LENGTH_SHORT).show()
                                    } else {
                                        FavoritesStore.add(
                                            context,
                                            FavoritesStore.Fav(
                                                url = favUri.toString(),
                                                title = entry.name,
                                                author = null,
                                                durationSec = 0L,
                                                isVideo = entry.isVideoKind,
                                                addedAt = System.currentTimeMillis()
                                            )
                                        )
                                        Toast.makeText(context, R.string.fav_added, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.cd_share), color = GoldTheme.OnBackground) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                        if (entry.fromTuneGrab) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.cd_move), color = GoldTheme.OnBackground) },
                                onClick = {
                                    menuExpanded = false
                                    onMove()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.cd_delete), color = GoldTheme.Danger) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
