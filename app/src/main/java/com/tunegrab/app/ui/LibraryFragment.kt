package com.tunegrab.app.ui

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tunegrab.app.PlayerActivity
import com.tunegrab.app.R
import com.tunegrab.app.playback.PlaybackService
import com.tunegrab.app.theme.TuneGrabTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer

/**
 * Biblioteca em Compose: casca que hospeda [LibraryScreen], mantendo toda a
 * lógica de arquivos, pastas, MediaStore, SAF, fila do player e permissões.
 */
class LibraryFragment : Fragment() {
    private var all: List<LibraryEntry> = emptyList()
    private var showVideos by mutableStateOf(false)
    private var audioQueue: List<LibraryEntry> = emptyList()

    private var currentFolder by mutableStateOf("")
    private var folders: List<LibraryFolders.LibFolder> = emptyList()
    private var rootFolderLabel by mutableStateOf("")
    private var query by mutableStateOf("")
    private var allFolderKeys: List<String> = emptyList()

    private var rows by mutableStateOf<List<LibRow>>(emptyList())
    private var audioCount by mutableIntStateOf(0)
    private var videoCount by mutableIntStateOf(0)
    private var hasMediaPermission by mutableStateOf(true)

    private var selectionMode by mutableStateOf(false)
    private var selectedKeys by mutableStateOf<Set<String>>(emptySet())
    private var movePick by mutableStateOf<MovePick?>(null)

    private var showNewFolderDialog by mutableStateOf(false)
    private var renameFolderTarget by mutableStateOf<LibraryFolders.LibFolder?>(null)
    private var folderOptionsTarget by mutableStateOf<LibraryFolders.LibFolder?>(null)
    private var deleteFolderTarget by mutableStateOf<LibraryFolders.LibFolder?>(null)
    private var deleteFileTarget by mutableStateOf<LibraryEntry?>(null)
    private var showDeleteSelectedDialog by mutableStateOf(false)

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            updateBanner()
            load()
        }

    private val deleteLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                Toast.makeText(context, R.string.lib_deleted, Toast.LENGTH_SHORT).show()
                load()
            } else {
                cant(R.string.lib_err_delete)
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setContent {
            TuneGrabTheme {
                val visibleFiles = rows.count { it is LibRow.File }
                val deleteInsideCount = deleteFolderTarget?.let { f ->
                    all.count {
                        it.fromTuneGrab && (it.folder == f.key || it.folder?.startsWith("${f.key}/") == true)
                    }
                } ?: 0
                val pick = movePick
                val moveBlocked = pick is MovePick.Folder && (
                    currentFolder == pick.key ||
                        currentFolder.startsWith("${pick.key}/") ||
                        currentFolder == pick.key.substringBeforeLast('/', "")
                    )

                LibraryScreen(
                    rows = rows,
                    crumbsText = crumbsLabel(),
                    currentFolder = currentFolder,
                    query = query,
                    showVideos = showVideos,
                    audioCount = audioCount,
                    videoCount = videoCount,
                    hasMediaPermission = hasMediaPermission,
                    selectionMode = selectionMode,
                    selectedKeys = selectedKeys,
                    visibleFileCount = visibleFiles,
                    movePick = pick,
                    moveBlocked = moveBlocked,
                    showNewFolderDialog = showNewFolderDialog,
                    renameFolderTarget = renameFolderTarget,
                    folderOptionsTarget = folderOptionsTarget,
                    deleteFolderTarget = deleteFolderTarget,
                    deleteFolderInsideCount = deleteInsideCount,
                    deleteFileTarget = deleteFileTarget,
                    showDeleteSelectedDialog = showDeleteSelectedDialog,
                    selectedCountForDelete = selectedEntries().size,
                    onRefresh = { load() },
                    onRequestPermission = {
                        try {
                            permLauncher.launch(LibraryFiles.mediaReadPermission())
                        } catch (t: Throwable) {
                            Log.w(TAG, "pedido de permissão falhou", t)
                        }
                    },
                    onQueryChange = { newQ ->
                        if (newQ != query) {
                            query = newQ
                            exitSelection()
                            render()
                        }
                    },
                    onSelectFilter = { videos ->
                        exitSelection()
                        showVideos = videos
                        render()
                    },
                    onEnterFolder = { f ->
                        if (query.isNotEmpty()) query = ""
                        enterFolder(f.folder.key)
                    },
                    onGoUp = { goUp() },
                    onFolderOptions = { f -> folderOptionsTarget = f.folder },
                    onMoveFolderStart = { f -> startMovePick(MovePick.Folder(f.key)) },
                    onOpenNewFolder = { showNewFolderDialog = true },
                    onDismissNewFolder = { showNewFolderDialog = false },
                    onConfirmNewFolder = { name ->
                        showNewFolderDialog = false
                        createFolder(name)
                    },
                    onOpenRenameFolder = { f -> renameFolderTarget = f },
                    onDismissRenameFolder = { renameFolderTarget = null },
                    onConfirmRenameFolder = { f, name ->
                        renameFolderTarget = null
                        renameFolder(f, name)
                    },
                    onDismissFolderOptions = { folderOptionsTarget = null },
                    onOpenDeleteFolder = { f -> deleteFolderTarget = f },
                    onDismissDeleteFolder = { deleteFolderTarget = null },
                    onConfirmDeleteFolder = { f ->
                        deleteFolderTarget = null
                        deleteFolderNow(f)
                    },
                    onPlay = { e -> play(e) },
                    onOpen = { e -> open(e) },
                    onShare = { e -> context?.let { LibraryFiles.share(it, e) } },
                    onMoveFileStart = { e -> startMovePick(MovePick.Files(listOf(e))) },
                    onRequestDeleteFile = { e -> deleteFileTarget = e },
                    onDismissDeleteFile = { deleteFileTarget = null },
                    onConfirmDeleteFile = { e ->
                        deleteFileTarget = null
                        deleteNow(e)
                    },
                    onEnterSelection = { first -> enterSelection(first) },
                    onToggleSelection = { e -> toggleSelection(e) },
                    onExitSelection = { exitSelection() },
                    onSelectAllVisible = { selectAllVisible() },
                    onMoveSelectedStart = { startMovePick(MovePick.Files(selectedEntries())) },
                    onRequestDeleteSelected = {
                        if (selectedEntries().isNotEmpty()) showDeleteSelectedDialog = true
                    },
                    onDismissDeleteSelected = { showDeleteSelectedDialog = false },
                    onConfirmDeleteSelected = {
                        showDeleteSelectedDialog = false
                        deleteMany(selectedEntries())
                    },
                    onCancelMovePick = { cancelMovePick() },
                    onConfirmMoveHere = { confirmMoveHere() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateBanner()
        load()
    }

    private fun updateBanner() {
        val ctx = context ?: return
        hasMediaPermission = LibraryFiles.hasMediaReadPermission(ctx)
    }

    private fun load() {
        val ctx = context ?: return
        lifecycleScope.launch {
            val (entries, folderLabel) = withContext(Dispatchers.IO) { LibraryFiles.listAll(ctx) }
            if (!isAdded) return@launch
            all = entries
            rootFolderLabel = folderLabel
            refreshFolders(ctx)
        }
    }

    private fun crumbsLabel(): String {
        if (currentFolder.isBlank()) return rootFolderLabel
        val ctx = context ?: return currentFolder
        val root = LibraryFolders.rootLabel(ctx)
        val path = currentFolder.split('/').joinToString(" › ")
        return "$root › $path"
    }

    private fun refreshFolders(ctx: android.content.Context) {
        lifecycleScope.launch {
            val (f, keys) = withContext(Dispatchers.IO) {
                LibraryFolders.listChildren(ctx, currentFolder, all) to
                    LibraryFolders.listAllKeys(ctx)
            }
            if (!isAdded) return@launch
            folders = f
            allFolderKeys = keys
            render()
        }
    }

    private fun enterFolder(key: String) {
        val ctx = context ?: return
        exitSelection()
        currentFolder = key
        refreshFolders(ctx)
    }

    private fun goUp() {
        val ctx = context ?: return
        exitSelection()
        currentFolder = currentFolder.substringBeforeLast('/', "")
        refreshFolders(ctx)
    }

    private fun render() {
        val ctx = context ?: return
        audioCount = all.count { !it.isVideoKind }
        videoCount = all.count { it.isVideoKind }

        if (query.isNotBlank()) {
            renderSearch(ctx)
            return
        }

        val shown = all.filter { it.isVideoKind == showVideos }
        val movingKey = (movePick as? MovePick.Folder)?.key
        val shownFolders = folders.filter { it.key != movingKey }.mapNotNull { f ->
            val prefix = "${f.key}/"
            val sub = all.filter {
                it.fromTuneGrab && (it.folder == f.key || it.folder?.startsWith(prefix) == true)
            }
            val kind = sub.count { it.isVideoKind == showVideos }
            if (kind > 0 || sub.isEmpty()) f.copy(items = kind) else null
        }

        val built = buildList {
            if (currentFolder.isBlank()) {
                if (shownFolders.isNotEmpty()) {
                    add(
                        LibRow.Section(
                            ctx.getString(R.string.lib_folders_section),
                            shownFolders.size,
                            own = true,
                            folders = true
                        )
                    )
                    addAll(shownFolders.map { LibRow.Folder(it) })
                }
                val own = shown.filter { it.fromTuneGrab && it.folder.isNullOrEmpty() }
                val others = shown.filter { !it.fromTuneGrab }
                if (own.isNotEmpty()) {
                    add(LibRow.Section(ctx.getString(R.string.lib_section_own), own.size, own = true))
                    addAll(own.map { LibRow.File(it) })
                }
                if (others.isNotEmpty()) {
                    add(LibRow.Section(ctx.getString(R.string.lib_section_others), others.size, own = false))
                    addAll(others.map { LibRow.File(it) })
                }
            } else {
                val parentKey = currentFolder.substringBeforeLast('/', "")
                val parentLabel = if (parentKey.isBlank()) {
                    LibraryFolders.rootLabel(ctx)
                } else {
                    parentKey.substringAfterLast('/')
                }
                add(LibRow.Up(parentLabel))
                if (shownFolders.isNotEmpty()) {
                    add(
                        LibRow.Section(
                            ctx.getString(R.string.lib_folders_section),
                            shownFolders.size,
                            own = true,
                            folders = true
                        )
                    )
                    addAll(shownFolders.map { LibRow.Folder(it) })
                }
                val inside = shown.filter { it.fromTuneGrab && it.folder == currentFolder }
                if (inside.isNotEmpty()) {
                    add(LibRow.Section(ctx.getString(R.string.lib_section_own), inside.size, own = true))
                    addAll(inside.map { LibRow.File(it) })
                }
                if (folders.isEmpty() && inside.isEmpty()) {
                    add(LibRow.Note(ctx.getString(R.string.lib_empty_folder_view)))
                }
            }
        }
        rows = built

        audioQueue = if (showVideos) emptyList() else {
            val own = if (currentFolder.isBlank()) {
                shown.filter { it.fromTuneGrab && it.folder.isNullOrEmpty() }
            } else {
                shown.filter { it.fromTuneGrab && it.folder == currentFolder }
            }
            if (currentFolder.isBlank()) own + shown.filter { !it.fromTuneGrab } else own
        }
    }

    private fun renderSearch(ctx: android.content.Context) {
        val q = query.trim().norm()
        val shownFolders = if (q.isEmpty()) {
            emptyList()
        } else {
            allFolderKeys.filter { k -> k.substringAfterLast('/').norm().contains(q) }
                .map { k ->
                    val prefix = "$k/"
                    val items = all.count {
                        it.fromTuneGrab && it.isVideoKind == showVideos &&
                            (it.folder == k || it.folder?.startsWith(prefix) == true)
                    }
                    LibraryFolders.LibFolder(k, k.substringAfterLast('/'), items)
                }
        }
        val shown = all.filter {
            it.isVideoKind == showVideos && it.name.norm().contains(q)
        }
        val own = shown.filter { it.fromTuneGrab }
        val others = shown.filter { !it.fromTuneGrab }

        rows = buildList {
            if (shownFolders.isNotEmpty()) {
                add(
                    LibRow.Section(
                        ctx.getString(R.string.lib_folders_section),
                        shownFolders.size,
                        own = true,
                        folders = true
                    )
                )
                addAll(shownFolders.map { LibRow.Folder(it) })
            }
            if (own.isNotEmpty()) {
                add(LibRow.Section(ctx.getString(R.string.lib_section_own), own.size, own = true))
                addAll(own.map { LibRow.File(it, locationLabel(ctx, it)) })
            }
            if (others.isNotEmpty()) {
                add(LibRow.Section(ctx.getString(R.string.lib_section_others), others.size, own = false))
                addAll(others.map { LibRow.File(it, locationLabel(ctx, it)) })
            }
        }
        audioQueue = if (showVideos) emptyList() else own + others
    }

    private fun locationLabel(ctx: android.content.Context, e: LibraryEntry): String? {
        val f = e.folder ?: return null
        if (f.isEmpty()) return LibraryFolders.rootLabel(ctx)
        val nm = f.substringAfterLast('/')
        return if (nm.isBlank()) ctx.getString(R.string.lib_folder_blank) else nm
    }

    private fun String.norm(): String = try {
        Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
    } catch (_: Throwable) {
        lowercase()
    }

    private fun play(e: LibraryEntry) {
        val ctx = context ?: return
        val uri = LibraryFiles.shareableUri(ctx, e)
        if (uri == Uri.EMPTY) return cant(R.string.lib_err_open)
        try {
            val i = Intent(ctx, PlayerActivity::class.java)
                .setDataAndType(uri, e.mime.ifBlank { "*/*" })
                .putExtra(PlayerActivity.EXTRA_TITLE, e.name)
                .putExtra(PlayerActivity.EXTRA_IS_VIDEO, e.isVideoKind)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!e.isVideoKind && audioQueue.size > 1) {
                val uris = ArrayList<String>(audioQueue.size)
                val titles = ArrayList<String>(audioQueue.size)
                var index = -1
                for (entry in audioQueue) {
                    val u = LibraryFiles.shareableUri(ctx, entry)
                    if (u == Uri.EMPTY) continue
                    if (index < 0 && entry.name == e.name && entry.size == e.size) {
                        index = uris.size
                    }
                    uris.add(u.toString())
                    titles.add(entry.name)
                }
                if (uris.size > 1 && index >= 0) {
                    i.putStringArrayListExtra(PlaybackService.EXTRA_QUEUE_URIS, uris)
                    i.putStringArrayListExtra(PlaybackService.EXTRA_QUEUE_TITLES, titles)
                    i.putExtra(PlaybackService.EXTRA_QUEUE_INDEX, index)
                }
            }
            startActivity(i)
        } catch (_: Throwable) {
            cant(R.string.player_err)
        }
    }

    private fun open(e: LibraryEntry) {
        val ctx = context ?: return
        val uri = LibraryFiles.shareableUri(ctx, e)
        if (uri == Uri.EMPTY) return cant(R.string.lib_err_open)
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, e.mime.ifBlank { "*/*" })
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (_: Throwable) {
            cant(R.string.lib_err_open)
        }
    }

    private fun deleteNow(e: LibraryEntry) {
        val ctx = context ?: return
        lifecycleScope.launch {
            var recoverable: android.content.IntentSender? = null
            var ok = withContext(Dispatchers.IO) {
                try {
                    when {
                        e.docUri != null ->
                            DocumentFile.fromSingleUri(ctx, e.docUri)?.delete() == true
                        e.mediaUri != null ->
                            ctx.contentResolver.delete(e.mediaUri, null, null) > 0
                        else ->
                            e.file?.delete() == true
                    }
                } catch (t: Throwable) {
                    if (Build.VERSION.SDK_INT >= 29 && t is RecoverableSecurityException) {
                        recoverable = t.userAction.actionIntent.intentSender
                    } else {
                        Log.w(TAG, "apagar falhou: ${e.name}", t)
                    }
                    false
                }
            }
            if (!isAdded) return@launch
            var sender = recoverable
            if (!ok && Build.VERSION.SDK_INT >= 30 && e.mediaUri != null) {
                val ask = try {
                    MediaStore.createDeleteRequest(
                        ctx.contentResolver, listOf(e.mediaUri)
                    ).intentSender
                } catch (t: Throwable) {
                    Log.w(TAG, "createDeleteRequest falhou: ${e.name}", t)
                    null
                }
                if (ask != null) {
                    sender = ask
                } else {
                    ok = withContext(Dispatchers.IO) { LibraryFiles.deleteViaFile(ctx, e) }
                    if (!isAdded) return@launch
                }
            }
            when {
                ok -> {
                    Toast.makeText(ctx, R.string.lib_deleted, Toast.LENGTH_SHORT).show()
                    load()
                }
                sender != null ->
                    deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                else -> cant(R.string.lib_err_delete)
            }
        }
    }

    private fun createFolder(rawName: String) {
        val ctx = context ?: return
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                LibraryFolders.create(ctx, currentFolder, rawName)
            }
            if (!isAdded) return@launch
            when (res) {
                is LibraryFolders.CreateResult.Created -> {
                    Toast.makeText(ctx, R.string.lib_folder_created, Toast.LENGTH_SHORT).show()
                    refreshFolders(ctx)
                }
                LibraryFolders.CreateResult.Exists -> cant(R.string.lib_err_folder_exists)
                LibraryFolders.CreateResult.Invalid -> cant(R.string.lib_err_folder_name)
                LibraryFolders.CreateResult.Failed -> cant(R.string.lib_err_folder_create)
            }
        }
    }

    private fun startMovePick(pick: MovePick) {
        when (pick) {
            is MovePick.Files -> {
                val owned = pick.entries.filter { it.fromTuneGrab }
                if (owned.isEmpty()) {
                    cant(R.string.lib_move_none)
                    return
                }
                movePick = MovePick.Files(owned)
            }
            is MovePick.Folder -> movePick = pick
        }
        if (query.isNotEmpty()) query = ""
        exitSelection()
        render()
    }

    private fun cancelMovePick() {
        if (movePick == null) return
        movePick = null
        render()
    }

    private fun confirmMoveHere() {
        val pick = movePick ?: return
        when (pick) {
            is MovePick.Files -> moveSelected(pick.entries, currentFolder)
            is MovePick.Folder -> moveFolderNow(pick.key)
        }
    }

    private fun moveFolderNow(key: String) {
        val ctx = context ?: return
        val target = currentFolder
        movePick = null
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                LibraryFolders.moveFolder(ctx, key, target)
            }
            if (!isAdded) return@launch
            when (res) {
                LibraryFolders.MoveFolderResult.Moved ->
                    Toast.makeText(ctx, R.string.lib_folder_moved, Toast.LENGTH_SHORT).show()
                LibraryFolders.MoveFolderResult.Exists ->
                    cant(R.string.lib_err_folder_exists)
                else -> cant(R.string.lib_err_folder_move)
            }
            load()
        }
    }

    private fun moveSelected(entries: List<LibraryEntry>, targetKey: String) {
        movePick = null
        val ctx = context ?: return
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                LibraryFolders.moveMany(ctx, entries, targetKey)
            }
            if (!isAdded) return@launch
            exitSelection()
            when {
                res.moved == 0 && res.same == entries.size ->
                    cant(R.string.lib_move_same)
                res.moved == 0 ->
                    cant(if (entries.size == 1) R.string.lib_err_move_one else R.string.lib_err_move)
                res.moved + res.same == entries.size -> {
                    val msg = if (res.moved == 1) {
                        ctx.getString(R.string.lib_moved_one)
                    } else {
                        ctx.getString(R.string.lib_moved_many, res.moved)
                    }
                    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                }
                else ->
                    Toast.makeText(
                        ctx,
                        ctx.getString(R.string.lib_move_partial, res.moved, entries.size),
                        Toast.LENGTH_LONG
                    ).show()
            }
            load()
        }
    }

    private fun renameFolder(f: LibraryFolders.LibFolder, rawName: String) {
        val ctx = context ?: return
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                LibraryFolders.renameFolder(ctx, f.key, rawName)
            }
            if (!isAdded) return@launch
            when (res) {
                is LibraryFolders.RenameResult.Renamed -> {
                    Toast.makeText(ctx, R.string.lib_folder_renamed, Toast.LENGTH_SHORT).show()
                    if (currentFolder == f.key || currentFolder.startsWith("${f.key}/")) {
                        val newName = LibraryFolders.sanitize(rawName) ?: f.name
                        val parent = f.key.substringBeforeLast('/', "")
                        val newKey = if (parent.isBlank()) newName else "$parent/$newName"
                        currentFolder = newKey + currentFolder.removePrefix(f.key)
                    }
                    load()
                }
                LibraryFolders.RenameResult.Exists -> cant(R.string.lib_err_folder_exists)
                LibraryFolders.RenameResult.Invalid -> cant(R.string.lib_err_folder_name)
                LibraryFolders.RenameResult.Failed -> cant(R.string.lib_err_folder_rename)
            }
        }
    }

    private fun deleteFolderNow(f: LibraryFolders.LibFolder) {
        val ctx = context ?: return
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                LibraryFolders.deleteFolder(ctx, f.key)
            }
            if (!isAdded) return@launch
            when {
                res.failed == 0 ->
                    Toast.makeText(ctx, R.string.lib_folder_deleted, Toast.LENGTH_SHORT).show()
                res.deleted > 0 ->
                    Toast.makeText(
                        ctx,
                        ctx.resources.getQuantityString(
                            R.plurals.lib_folder_delete_left, res.failed, res.failed
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                else -> cant(R.string.lib_err_folder_delete)
            }
            if (currentFolder == f.key || currentFolder.startsWith("${f.key}/")) {
                currentFolder = f.key.substringBeforeLast('/', "")
            }
            load()
        }
    }

    private fun enterSelection(first: LibraryEntry) {
        if (!selectionMode) {
            selectionMode = true
            selectedKeys = setOf(libEntryKey(first))
        } else {
            selectedKeys = selectedKeys + libEntryKey(first)
        }
    }

    private fun toggleSelection(entry: LibraryEntry) {
        val k = libEntryKey(entry)
        val next = if (k in selectedKeys) selectedKeys - k else selectedKeys + k
        if (next.isEmpty()) {
            exitSelection()
        } else {
            selectedKeys = next
        }
    }

    private fun exitSelection() {
        if (!selectionMode && selectedKeys.isEmpty()) return
        selectionMode = false
        selectedKeys = emptySet()
    }

    private fun selectAllVisible() {
        selectionMode = true
        selectedKeys = rows.filterIsInstance<LibRow.File>().map { libEntryKey(it.entry) }.toSet()
    }

    private fun selectedEntries(): List<LibraryEntry> =
        rows.filterIsInstance<LibRow.File>().map { it.entry }.filter { libEntryKey(it) in selectedKeys }

    private fun deleteMany(entries: List<LibraryEntry>) {
        val ctx = context ?: return
        lifecycleScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                entries.count { LibraryFiles.delete(ctx, it) }
            }
            if (!isAdded) return@launch
            exitSelection()
            when {
                deleted == entries.size ->
                    Toast.makeText(
                        ctx,
                        ctx.resources.getQuantityString(
                            R.plurals.lib_sel_deleted, deleted, deleted
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                deleted > 0 ->
                    Toast.makeText(
                        ctx,
                        ctx.getString(R.string.lib_sel_partial, deleted, entries.size),
                        Toast.LENGTH_LONG
                    ).show()
                else -> cant(R.string.lib_err_delete)
            }
            load()
        }
    }

    private fun cant(msgRes: Int) {
        context?.let { Toast.makeText(it, msgRes, Toast.LENGTH_SHORT).show() }
    }

    companion object {
        private const val TAG = "TuneGrab"
    }
}
