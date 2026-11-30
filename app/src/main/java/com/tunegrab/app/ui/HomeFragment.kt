package com.tunegrab.app.ui

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tunegrab.app.DlpMetadata
import com.tunegrab.app.DlpPickerSheet
import com.tunegrab.app.DownloadRequest
import com.tunegrab.app.FormatPickerSheet
import com.tunegrab.app.FormatPrefs
import com.tunegrab.app.MainActivity
import com.tunegrab.app.PlayerActivity
import com.tunegrab.app.PlaylistSheet
import com.tunegrab.app.R
import com.tunegrab.app.TuneGrabApp
import com.tunegrab.app.download.DownloadHelpers
import com.tunegrab.app.download.DownloadService
import com.tunegrab.app.security.YoutubeLinks
import com.tunegrab.app.theme.TuneGrabTheme
import com.tunegrab.app.update.UpdateChecker
import com.tunegrab.app.update.UpdateDownloadState
import com.tunegrab.app.update.UpdateInstaller
import com.tunegrab.app.yt.YtExtractor
import com.tunegrab.app.yt.potoken.PoTokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ParsingException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream

/**
 * Aba principal: cola um link do YouTube, escolhe formato/qualidade (ou
 * reproduz direto sem baixar) e envia pro DownloadService. A UI vive em
 * [HomeScreen] (Jetpack Compose).
 */
class HomeFragment : Fragment() {
    private var urlText by mutableStateOf("")
    private var statusText by mutableStateOf("")
    private var busy by mutableStateOf(false)

    private var updateInfo by mutableStateOf<UpdateChecker.UpdateInfo?>(null)
    private var updateDownloading by mutableStateOf(false)
    private var updatePercent by mutableIntStateOf(0)

    private var updateNotesDialogFor by mutableStateOf<UpdateChecker.UpdateInfo?>(null)
    private var updateMeteredDialogFor by mutableStateOf<UpdateChecker.UpdateInfo?>(null)
    private var pendingMeteredAction by mutableStateOf<(() -> Unit)?>(null)

    private var pendingAction: (() -> Unit)? = null
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            val action = pendingAction
            pendingAction = null
            action?.invoke()
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        if (statusText.isEmpty()) statusText = getString(R.string.status_idle)
        return ComposeView(requireContext()).apply {
            setContent {
                TuneGrabTheme {
                    HomeScreen(
                        urlText = urlText,
                        onUrlChange = { urlText = it },
                        statusText = statusText,
                        busy = busy,
                        updateInfo = updateInfo,
                        updateDownloading = updateDownloading,
                        updatePercent = updatePercent,
                        updateNotesDialogFor = updateNotesDialogFor,
                        updateMeteredDialogFor = updateMeteredDialogFor,
                        showDownloadMeteredDialog = pendingMeteredAction != null,
                        onOpenSettings = { (activity as? MainActivity)?.openTab(R.id.navSettings) },
                        onPaste = { pasteFromClipboard() },
                        onPlay = { onPlayClicked() },
                        onDownload = { onDownloadClicked() },
                        onTapUpdateCard = { info -> onUpdateCardTapped(info) },
                        onDismissUpdateCard = { info ->
                            updateInfo = null
                            context?.let { UpdateChecker.dismiss(it, info.version) }
                        },
                        onDismissUpdateNotes = { updateNotesDialogFor = null },
                        onConfirmUpdateNotes = { info ->
                            updateNotesDialogFor = null
                            maybeStartUpdateDownload(info)
                        },
                        onDismissUpdateMetered = { updateMeteredDialogFor = null },
                        onConfirmUpdateMetered = { info ->
                            updateMeteredDialogFor = null
                            startUpdateDownload(info)
                        },
                        onDismissDownloadMetered = { pendingMeteredAction = null },
                        onConfirmDownloadMetered = {
                            val act = pendingMeteredAction
                            pendingMeteredAction = null
                            act?.invoke()
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val main = activity as? MainActivity
        val pending = main?.consumePendingSharedUrl()
        if (pending != null) {
            handleSharedUrl(pending, autoplay = main.consumePendingAutoPlay())
        }

        val emAndamento = UpdateDownloadState.info
        if (emAndamento != null && (UpdateDownloadState.downloading || UpdateDownloadState.done)) {
            showUpdateCard(emAndamento)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            val info = UpdateChecker.check(ctx)
            if (info == null || !isAdded) return@launch
            val busyUpdate = UpdateDownloadState.info
            val emCurso = busyUpdate != null &&
                (UpdateDownloadState.downloading || UpdateDownloadState.done)
            showUpdateCard(if (emCurso) busyUpdate!! else info)
        }
    }

    fun handleSharedUrl(shared: String, autoplay: Boolean = false) {
        urlText = shared
        if (autoplay) {
            onPlayClicked()
        } else {
            onDownloadClicked()
        }
    }

    private fun onDownloadClicked() {
        if (busy) return
        val url = extractUrl()
        if (url.isNullOrBlank()) {
            setStatus(getString(R.string.err_invalid_url))
            return
        }
        if (YtExtractor.isPlaylistUrl(url)) {
            startPlaylist(url)
            return
        }
        busy = true
        setStatus(getString(R.string.status_fetching))
        lifecycleScope.launch {
            try {
                val verified = fetchAndVerify(url)
                if (verified.audio.isEmpty() && verified.video.isEmpty()) {
                    try {
                        dlpRescue(url)
                    } catch (t2: Throwable) {
                        Log.e(TAG, "Resgate yt-dlp falhou (faixas bloqueadas)", t2)
                        setStatus(getString(R.string.err_streams_blocked))
                    }
                    return@launch
                }
                val ctx = context ?: return@launch
                setStatus(getString(R.string.status_pick_format))
                FormatPickerSheet(
                    ctx,
                    verified.info,
                    verified.audio,
                    verified.video
                ) { request ->
                    ensurePermissionsThen { confirmMeteredThen { start(request) } }
                }.show()
            } catch (t: Throwable) {
                if (isBotCheckBlock(t)) {
                    try {
                        dlpRescue(url)
                    } catch (t2: Throwable) {
                        Log.e(TAG, "Resgate yt-dlp também falhou", t2)
                        setStatus(getString(R.string.err_generic, friendlyError(t2)))
                    }
                } else {
                    Log.e(TAG, "Falha ao buscar vídeo", t)
                    setStatus(getString(R.string.err_generic, friendlyError(t)))
                }
            } finally {
                busy = false
            }
        }
    }

    private fun onPlayClicked() {
        if (busy) return
        val url = extractUrl()
        if (url.isNullOrBlank()) {
            setStatus(getString(R.string.err_invalid_url))
            return
        }
        if (YtExtractor.isPlaylistUrl(url)) {
            setStatus(getString(R.string.pl_play_error))
            return
        }
        busy = true
        setStatus(getString(R.string.status_fetching))
        lifecycleScope.launch {
            try {
                val verified = fetchAndVerify(url)
                val title = verified.info.name
                val sourceUrl = verified.info.originalUrl ?: url
                val video = verified.video.firstOrNull()
                val audio = verified.audio.firstOrNull()
                when {
                    video != null || audio != null -> {
                        setStatus(getString(R.string.status_opening_player))
                        val hd = withContext(Dispatchers.IO) { pickHdStreams(verified) }
                        val ctx = context ?: return@launch
                        val intent = when {
                            hd != null -> PlayerActivity.remoteVideoHd(
                                ctx, hd.first, hd.second, title,
                                fallbackUrl = video?.url,
                                sourceUrl = sourceUrl,
                                sourceAuthor = verified.info.uploaderName,
                                sourceDurationSec = verified.info.duration
                            )
                            video != null -> PlayerActivity.remoteVideo(
                                ctx, video.url!!, title,
                                sourceUrl = sourceUrl,
                                sourceAuthor = verified.info.uploaderName,
                                sourceDurationSec = verified.info.duration
                            )
                            else -> PlayerActivity.remoteAudio(
                                ctx, audio!!.url!!, title,
                                sourceUrl = sourceUrl,
                                sourceAuthor = verified.info.uploaderName,
                                sourceDurationSec = verified.info.duration
                            )
                        }
                        startActivity(intent)
                        setStatus(getString(R.string.status_idle))
                    }
                    else -> setStatus(getString(R.string.err_no_stream_play))
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Falha ao buscar vídeo para reproduzir", t)
                setStatus(getString(R.string.err_generic, friendlyError(t)))
            } finally {
                busy = false
            }
        }
    }

    private fun pickHdStreams(v: VerifiedStreams): Pair<String, String>? {
        val audioUrl = v.audio.firstOrNull()?.url ?: return null
        val candidates = v.info.videoOnlyStreams.filter { it.height in 361..720 }
        if (candidates.isEmpty()) return null
        val ordered = candidates.filter { it.format == MediaFormat.MPEG_4 } +
            candidates.filter { it.format != MediaFormat.MPEG_4 }
        val best = YtExtractor.filterWorking(ordered.sortedByDescending { it.height }) { it.url }
            .firstOrNull() ?: return null
        return (best.url ?: return null) to audioUrl
    }

    private class VerifiedStreams(
        val info: StreamInfo,
        val audio: List<AudioStream>,
        val video: List<VideoStream>
    )

    private suspend fun fetchAndVerify(url: String): VerifiedStreams {
        var info = withContext(Dispatchers.IO) { fetchWithRetry(url) }
        setStatus(getString(R.string.status_checking))
        var audio = withContext(Dispatchers.IO) { YtExtractor.workingAudio(info) }
        var video = withContext(Dispatchers.IO) { YtExtractor.workingVideo(info) }
        if (audio.isEmpty() && video.isEmpty() && !PoTokenManager.inCooldown()) {
            Log.w(TAG, "Todas as URLs falharam no teste; renovando sessão de PoToken e buscando de novo")
            withContext(Dispatchers.IO) { PoTokenManager.invalidate() }
            info = withContext(Dispatchers.IO) { fetchWithRetry(url) }
            setStatus(getString(R.string.status_checking))
            audio = withContext(Dispatchers.IO) { YtExtractor.workingAudio(info) }
            video = withContext(Dispatchers.IO) { YtExtractor.workingVideo(info) }
        }
        return VerifiedStreams(info, audio, video)
    }

    private suspend fun fetchWithRetry(url: String, maxAttempts: Int = 3): StreamInfo {
        var last: Throwable? = null
        repeat(maxAttempts) { attempt ->
            try {
                return YtExtractor.fetch(url)
            } catch (t: Throwable) {
                last = t
                if (t !is SignInConfirmNotBotException || attempt == maxAttempts - 1) throw t
                if (attempt == 0) {
                    Log.w(TAG, "Bot-check do YouTube na 1ª tentativa; renovando sessão de PoToken")
                    withContext(Dispatchers.IO) { PoTokenManager.invalidate() }
                    delay(5000)
                } else {
                    Log.w(TAG, "Bot-check na ${attempt + 1}ª tentativa; mantendo a sessão e aguardando mais")
                    delay(10_000)
                }
            }
        }
        throw last ?: IllegalStateException("fetch falhou sem exceção")
    }

    private fun start(request: DownloadRequest) {
        val prepared = intentFor(request) ?: return
        launchService(prepared.first)
        setStatus(prepared.second)
    }

    private fun confirmMeteredThen(then: () -> Unit) {
        val ctx = context ?: run { then(); return }
        if (!FormatPrefs.meteredWarningOn(ctx) || !UpdateInstaller.isOnMetered(ctx)) {
            then()
            return
        }
        pendingMeteredAction = then
    }

    private fun intentFor(request: DownloadRequest, ctx: Context? = null): Pair<Intent, String>? {
        val appCtx = (ctx ?: context)?.applicationContext ?: return null
        val fileBase = sanitize(request.title)
        return when (request) {
            is DownloadRequest.Mp3 -> {
                val url = request.source.url
                if (url.isNullOrBlank()) {
                    Toast.makeText(appCtx, R.string.err_no_audio, Toast.LENGTH_SHORT).show()
                    return null
                }
                val fileName = "$fileBase.mp3"
                val intent = DownloadService.mp3Intent(appCtx, request.title, url, fileName, request.bitrateKbps)
                if (request.videoUrl != null) {
                    intent.putExtra(DownloadService.EXTRA_VIDEO_URL, request.videoUrl)
                    intent.putExtra(DownloadService.EXTRA_FORMAT, "mp3")
                }
                intent to appCtx.getString(R.string.status_converting, "${request.bitrateKbps}")
            }
            is DownloadRequest.M4a -> directIntent(
                appCtx,
                request.title,
                request.stream,
                request.videoUrl,
                suffix = request.stream.format?.suffix ?: "m4a",
                mime = request.stream.format?.mimeType ?: "audio/mp4",
                engineFormat = "m4a",
                engineBitrate = request.stream.averageBitrate
            )
            is DownloadRequest.Webm -> directIntent(
                appCtx,
                request.title,
                request.stream,
                request.videoUrl,
                suffix = request.stream.format?.suffix ?: "webm",
                mime = request.stream.format?.mimeType ?: "audio/webm",
                engineFormat = "opus",
                engineBitrate = request.stream.averageBitrate
            )
            is DownloadRequest.Mp4 -> directIntent(
                appCtx,
                request.title,
                request.stream,
                request.videoUrl,
                suffix = if (request.height > 1080) "mkv" else "mp4",
                mime = if (request.height > 1080) {
                    "video/x-matroska"
                } else {
                    request.stream?.format?.mimeType ?: "video/mp4"
                },
                engineFormat = "mp4",
                maxHeight = request.height
            )
        }
    }

    private fun directIntent(
        appCtx: Context,
        title: String,
        stream: Any?,
        videoUrl: String?,
        suffix: String,
        mime: String,
        engineFormat: String,
        engineBitrate: Int = 0,
        maxHeight: Int = 0
    ): Pair<Intent, String>? {
        val url = when (stream) {
            is AudioStream -> stream.url
            is VideoStream -> stream.url
            else -> null
        }
        if (url.isNullOrBlank() && videoUrl.isNullOrBlank()) {
            Toast.makeText(appCtx, R.string.err_no_audio, Toast.LENGTH_SHORT).show()
            return null
        }
        val fileName = sanitize(title) + "." + suffix
        val intent = DownloadService.intent(appCtx, title, url ?: "", fileName, mime)
        if (videoUrl != null) {
            intent.putExtra(DownloadService.EXTRA_VIDEO_URL, videoUrl)
            intent.putExtra(DownloadService.EXTRA_FORMAT, engineFormat)
            if (maxHeight > 0) intent.putExtra(DownloadService.EXTRA_MAX_HEIGHT, maxHeight)
            if (engineBitrate > 0) intent.putExtra(DownloadService.EXTRA_BITRATE, engineBitrate)
        }
        return intent to appCtx.getString(R.string.status_downloading)
    }

    private fun launchService(intent: Intent, ctx: Context? = null) {
        val c = (ctx ?: context)?.applicationContext ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            ContextCompat.startForegroundService(c, intent)
        } else {
            c.startService(intent)
        }
        if (isAdded) {
            (activity as? MainActivity)?.openTab(R.id.navDownloads)
        }
    }

    private fun startPlaylist(url: String) {
        if (busy) return
        busy = true
        setStatus(getString(R.string.pl_fetching))
        lifecycleScope.launch {
            try {
                val pl = withContext(Dispatchers.IO) { YtExtractor.fetchPlaylist(url) }
                if (!isAdded) return@launch
                if (pl.items.isEmpty()) {
                    setStatus(getString(R.string.pl_empty))
                    return@launch
                }
                setStatus(getString(R.string.status_pick_format))
                ensurePermissionsThen {
                    val ctx = context ?: return@ensurePermissionsThen
                    var sheet: PlaylistSheet? = null
                    sheet = PlaylistSheet(ctx, pl) { format, quality ->
                        sheet?.let { s -> confirmMeteredThen { runPlaylist(pl, format, quality, s) } }
                    }
                    sheet.show()
                }
            } catch (t: Throwable) {
                if (isBotCheckBlock(t)) {
                    try {
                        dlpPlaylistRescue(url)
                    } catch (t2: Throwable) {
                        Log.e(TAG, "Resgate da playlist também falhou", t2)
                        setStatus(getString(R.string.err_generic, friendlyError(t2)))
                    }
                } else {
                    Log.e(TAG, "Falha ao buscar playlist", t)
                    setStatus(getString(R.string.err_generic, friendlyError(t)))
                }
            } finally {
                busy = false
            }
        }
    }

    private fun runPlaylist(
        pl: YtExtractor.PlaylistMeta,
        format: String,
        quality: String,
        sheet: PlaylistSheet
    ) {
        val appCtx = context?.applicationContext ?: return
        val total = pl.items.size
        var ok = 0
        var fail = 0
        var extractionBlocked = false
        TuneGrabApp.appScope.launch {
            for ((idx, item) in pl.items.withIndex()) {
                if (sheet.cancelled) return@launch
                sheet.setProgress(idx, total, item.name)
                var prepared: Pair<Intent, String>? = null
                try {
                    val info = fetchWithRetry(item.url, if (extractionBlocked) 1 else 3)
                    extractionBlocked = false
                    val request = playlistRequest(info, format, quality)
                    prepared = request?.let { intentFor(it, appCtx) }
                } catch (t: Throwable) {
                    extractionBlocked = true
                    Log.w(
                        TAG,
                        "playlist: extração de '${item.name}' falhou; entra direto via yt-dlp",
                        t
                    )
                }
                if (prepared == null) {
                    prepared = fallbackIntent(appCtx, item, format, quality)
                }
                if (prepared == null) {
                    fail++
                } else {
                    launchService(prepared.first, appCtx)
                    ok++
                }
                delay(1200)
            }
            sheet.finished(ok, fail)
        }
    }

    private fun fallbackIntent(
        appCtx: Context,
        item: YtExtractor.PlaylistMeta.Item,
        format: String,
        quality: String
    ): Pair<Intent, String>? {
        val title = item.name.ifBlank { "video" }
        val base = sanitize(title)
        val intent = when (format) {
            FormatPrefs.FORMAT_MP3 ->
                DownloadService.mp3Intent(appCtx, title, "", "$base.mp3", quality.toIntOrNull() ?: 320)
                    .apply {
                        putExtra(DownloadService.EXTRA_VIDEO_URL, item.url)
                        putExtra(DownloadService.EXTRA_FORMAT, "mp3")
                    }
            FormatPrefs.FORMAT_M4A -> directFallback(appCtx, title, "$base.m4a", item.url, "m4a", "audio/mp4")
            FormatPrefs.FORMAT_OPUS -> directFallback(appCtx, title, "$base.webm", item.url, "opus", "audio/webm")
            else ->
                directFallback(
                    appCtx, title,
                    "$base.${if ((quality.toIntOrNull() ?: 1080) > 1080) "mkv" else "mp4"}",
                    item.url, "mp4", "video/mp4"
                ).apply {
                    val height = quality.toIntOrNull() ?: 1080
                    putExtra(DownloadService.EXTRA_MAX_HEIGHT, height)
                }
        }
        return intent to appCtx.getString(R.string.status_downloading)
    }

    private fun directFallback(
        appCtx: Context,
        title: String,
        fileName: String,
        videoUrl: String,
        engineFormat: String,
        mime: String
    ): Intent = DownloadService.intent(appCtx, title, "", fileName, mime).apply {
        putExtra(DownloadService.EXTRA_VIDEO_URL, videoUrl)
        putExtra(DownloadService.EXTRA_FORMAT, engineFormat)
        putExtra(DownloadService.EXTRA_BITRATE, 0)
    }

    private fun isBotCheckBlock(t: Throwable): Boolean {
        if (t is SignInConfirmNotBotException || t is ReCaptchaException) return true
        val msg = (t.message ?: "").lowercase()
        return listOf(
            "not a bot",
            "sign in to confirm",
            "anti-bot",
            "bot check",
            "recaptcha"
        ).any { it in msg }
    }

    private suspend fun dlpRescue(url: String) {
        Log.w(TAG, "bot-check persistente; modo de resgate yt-dlp (vídeo)")
        if (!isAdded) return
        setStatus(getString(R.string.status_rescue))
        val appCtx = context?.applicationContext ?: return
        val meta = withContext(Dispatchers.IO) { DlpMetadata.video(appCtx, url) }
        if (!isAdded) return
        val ctx = context ?: return
        setStatus(getString(R.string.status_pick_format))
        DlpPickerSheet(ctx, meta) { format, quality ->
            ensurePermissionsThen { confirmMeteredThen { startDlp(meta, format, quality) } }
        }.show()
    }

    private fun startDlp(meta: DlpMetadata.VideoMeta, format: String, quality: String) {
        val prepared = dlpIntentFor(meta, format, quality) ?: return
        launchService(prepared.first)
        setStatus(prepared.second)
    }

    private fun dlpIntentFor(
        meta: DlpMetadata.VideoMeta,
        format: String,
        quality: String
    ): Pair<Intent, String>? {
        val appCtx = context?.applicationContext ?: return null
        val title = meta.title
        val base = sanitize(title)
        val videoUrl = meta.webUrl
        val intent: Intent = when (format) {
            FormatPrefs.FORMAT_MP3 -> DownloadService.mp3Intent(
                appCtx, title, "", "$base.mp3", quality.toIntOrNull() ?: 320
            ).apply {
                putExtra(DownloadService.EXTRA_VIDEO_URL, videoUrl)
                putExtra(DownloadService.EXTRA_FORMAT, "mp3")
            }
            FormatPrefs.FORMAT_M4A -> directFallback(appCtx, title, "$base.m4a", videoUrl, "m4a", "audio/mp4")
                .apply { putExtra(DownloadService.EXTRA_BITRATE, quality.toIntOrNull() ?: 0) }
            FormatPrefs.FORMAT_OPUS -> directFallback(appCtx, title, "$base.webm", videoUrl, "opus", "audio/webm")
                .apply { putExtra(DownloadService.EXTRA_BITRATE, quality.toIntOrNull() ?: 0) }
            else -> {
                val height = quality.toIntOrNull() ?: 1080
                directFallback(
                    appCtx, title,
                    "$base.${if (height > 1080) "mkv" else "mp4"}",
                    videoUrl, "mp4", "video/mp4"
                ).apply { putExtra(DownloadService.EXTRA_MAX_HEIGHT, height) }
            }
        }
        return intent to appCtx.getString(R.string.status_downloading)
    }

    private suspend fun dlpPlaylistRescue(url: String) {
        Log.w(TAG, "bot-check na playlist; modo de resgate yt-dlp (lista)")
        if (!isAdded) return
        setStatus(getString(R.string.status_rescue))
        val appCtx = context?.applicationContext ?: return
        val pl = withContext(Dispatchers.IO) { DlpMetadata.playlist(appCtx, url) }
        if (!isAdded) return
        if (pl.items.isEmpty()) {
            setStatus(getString(R.string.pl_empty))
            return
        }
        setStatus(getString(R.string.status_pick_format))
        ensurePermissionsThen {
            val ctx = context ?: return@ensurePermissionsThen
            var sheet: PlaylistSheet? = null
            sheet = PlaylistSheet(ctx, pl) { format, quality ->
                sheet?.let { s -> confirmMeteredThen { runPlaylist(pl, format, quality, s) } }
            }
            sheet.show()
        }
    }

    private fun playlistRequest(
        info: StreamInfo,
        format: String,
        quality: String
    ): DownloadRequest? {
        val videoUrl = info.originalUrl ?: info.url
        val audio = YtExtractor.audioOptions(info)
        val video = YtExtractor.videoOptions(info)
        return when (format) {
            FormatPrefs.FORMAT_MP3 -> {
                val src = audio.firstOrNull { it.format?.name == "M4A" }
                    ?: audio.firstOrNull()
                    ?: return null
                DownloadRequest.Mp3(info.name, src, quality.toIntOrNull() ?: 320, videoUrl)
            }
            FormatPrefs.FORMAT_M4A -> {
                val m4a = audio.filter { it.format?.name == "M4A" }
                    .sortedByDescending { it.averageBitrate }
                val stream = (if (quality == FormatPrefs.PICK_SMALL) {
                    m4a.lastOrNull()
                } else {
                    m4a.firstOrNull()
                }) ?: return null
                DownloadRequest.M4a(info.name, stream, videoUrl)
            }
            FormatPrefs.FORMAT_OPUS -> {
                val opus = audio.filter {
                    it.format == MediaFormat.WEBMA ||
                        it.format == MediaFormat.WEBMA_OPUS
                }.sortedByDescending { it.averageBitrate }
                val stream = opus.firstOrNull() ?: return null
                DownloadRequest.Webm(info.name, stream, videoUrl)
            }
            else -> {
                val chosen = quality.toIntOrNull() ?: return null
                val stream = video.filter { it.height <= chosen }
                    .maxByOrNull { it.height }
                    ?: video.minByOrNull { it.height }
                DownloadRequest.Mp4(info.name, stream, chosen, videoUrl)
            }
        }
    }

    private fun ensurePermissionsThen(action: () -> Unit) {
        val ctx = context ?: return
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
        if (needed.isNotEmpty()) {
            pendingAction = action
            permissionLauncher.launch(needed.toTypedArray())
            return
        }
        action()
    }

    private fun sanitize(name: String): String =
        DownloadHelpers.sanitizeFileName(name).take(80)

    private fun friendlyError(t: Throwable): String {
        if (t !is SignInConfirmNotBotException && t !is ReCaptchaException && isBotCheckBlock(t)) {
            return getString(R.string.err_bot_check_dlp)
        }
        return when (t) {
            is ReCaptchaException -> getString(R.string.err_recaptcha)
            is ContentNotAvailableException -> getString(R.string.err_unavailable)
            is SignInConfirmNotBotException -> when {
                PoTokenManager.inCooldown() -> getString(R.string.err_bot_check_cooldown)
                PoTokenManager.lastFailureMessage() != null ->
                    getString(R.string.err_bot_check_reason, PoTokenManager.lastFailureMessage())
                else -> getString(R.string.err_bot_check)
            }
            is ParsingException, is IllegalArgumentException -> getString(R.string.err_invalid_url)
            else -> "${t.javaClass.simpleName}: ${t.message ?: getString(R.string.err_generic_short)}"
        }
    }

    private fun setStatus(text: String) {
        statusText = text
    }

    private fun extractUrl(): String? =
        Regex("https?://\\S+").find(urlText)
            ?.value
            ?.trim('"', '\'', ')', '>', '<')
            ?.let(YoutubeLinks::downloadUrl)

    private fun pasteFromClipboard() {
        val ctx = context ?: return
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val text = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        if (text.isBlank()) {
            Toast.makeText(ctx, R.string.paste_empty, Toast.LENGTH_SHORT).show()
            return
        }
        urlText = text.trim()
    }

    private fun showUpdateCard(info: UpdateChecker.UpdateInfo) {
        updateInfo = info
        val st = UpdateDownloadState
        if (st.isCurrent(info)) {
            updateDownloading = st.downloading
            updatePercent = st.percent
        }
    }

    private fun onUpdateCardTapped(info: UpdateChecker.UpdateInfo) {
        val ctx = context ?: return
        if (updateDownloading ||
            (UpdateDownloadState.isCurrent(info) && UpdateDownloadState.downloading)
        ) return
        if (UpdateInstaller.isReady(ctx, info)) {
            installUpdate(info)
            return
        }
        updateNotesDialogFor = info
    }

    private fun maybeStartUpdateDownload(info: UpdateChecker.UpdateInfo) {
        val ctx = context ?: return
        if (UpdateInstaller.isOnMetered(ctx)) {
            updateMeteredDialogFor = info
        } else {
            startUpdateDownload(info)
        }
    }

    private fun startUpdateDownload(info: UpdateChecker.UpdateInfo) {
        val appCtx = context?.applicationContext ?: return
        UpdateDownloadState.begin(info)
        updateInfo = info
        updateDownloading = true
        updatePercent = 0
        TuneGrabApp.appScope.launch {
            try {
                UpdateInstaller.download(appCtx, info) { pct ->
                    UpdateDownloadState.percent = pct
                    TuneGrabApp.appScope.launch(Dispatchers.Main) {
                        updatePercent = pct
                    }
                }
                UpdateDownloadState.downloading = false
                UpdateDownloadState.done = true
                TuneGrabApp.appScope.launch(Dispatchers.Main) {
                    updateDownloading = false
                    Toast.makeText(appCtx, R.string.upd_ready_toast, Toast.LENGTH_SHORT).show()
                }
            } catch (_: Throwable) {
                UpdateDownloadState.downloading = false
                UpdateDownloadState.failed = true
                TuneGrabApp.appScope.launch(Dispatchers.Main) {
                    updateDownloading = false
                    Toast.makeText(appCtx, R.string.upd_err_download, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun installUpdate(info: UpdateChecker.UpdateInfo) {
        val ctx = context ?: return
        if (UpdateInstaller.needsInstallPermission(ctx)) {
            Toast.makeText(ctx, R.string.upd_need_permission, Toast.LENGTH_LONG).show()
            try {
                ctx.startActivity(UpdateInstaller.unknownSourcesScreen(ctx))
            } catch (_: Throwable) {
            }
            return
        }
        try {
            ctx.startActivity(UpdateInstaller.installIntent(ctx, info))
        } catch (_: Throwable) {
            Toast.makeText(ctx, R.string.upd_err_install, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val TAG = "TuneGrab"
    }
}
