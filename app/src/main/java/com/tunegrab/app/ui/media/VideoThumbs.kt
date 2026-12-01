package com.tunegrab.app.ui.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tunegrab.app.ui.LibraryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * MINIATURA DE VÍDEO (v0.25.0, pedido do autor): tira um quadro do próprio
 * arquivo baixado — nada de rede, nada de arquivo extra na pasta do usuário.
 * Funciona nos vídeos que já estão no aparelho, inclusive os antigos.
 *
 * Cache em duas camadas: memória (LRU de 24) e um JPEG pequeno em
 * `cacheDir/video_thumbs`, nomeado pela [ThumbKey] — então o mesmo vídeo não
 * é decodificado de novo a cada rolagem nem a cada abertura do app. O sistema
 * pode limpar `cacheDir` quando quiser; se limpar, a miniatura é refeita.
 */
object VideoThumbs {

    /** Largura da miniatura em pixels: 384 cabe folgado numa linha de lista e
     *  ainda sobra nitidez em tela densa. */
    private const val TARGET_WIDTH = 384
    private const val JPEG_QUALITY = 82
    private const val FOLDER = "video_thumbs"

    private val memory = LruCache<String, Bitmap>(24)

    /** De onde o arquivo pode ser aberto: MediaStore, pasta escolhida ou disco. */
    fun uriOf(entry: LibraryEntry): Uri? =
        entry.mediaUri ?: entry.docUri ?: entry.file?.let { Uri.fromFile(it) }

    /** Miniatura pronta (memória → disco → quadro do vídeo). null = sem miniatura. */
    suspend fun load(
        context: Context,
        uri: Uri,
        lastModifiedMs: Long = 0L
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = ThumbKey.of(uri.toString(), lastModifiedMs)
        if (key.isEmpty()) return@withContext null

        memory.get(key)?.let { return@withContext it }

        val cached = File(dir(context), "$key.jpg")
        if (cached.exists()) {
            BitmapFactory.decodeFile(cached.absolutePath)?.let {
                memory.put(key, it)
                return@withContext it
            }
        }

        val frame = decode(context, uri) ?: return@withContext null
        runCatching {
            cached.outputStream().use { frame.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        }
        memory.put(key, frame)
        frame
    }

    private fun dir(context: Context): File =
        File(context.cacheDir, FOLDER).apply { mkdirs() }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            // 1s pra dentro: evita o quadro preto do começo de muitos vídeos
            val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
                ?: return null
            scale(frame)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scale(source: Bitmap): Bitmap {
        if (source.width <= TARGET_WIDTH) return source
        val height = (source.height * (TARGET_WIDTH.toFloat() / source.width)).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, TARGET_WIDTH, height, true)
    }
}

/**
 * Miniatura 16:9 com canto arredondado. Enquanto o quadro não chega (ou se o
 * arquivo não abrir), mostra o [fallback] — na prática o ícone de filme que já
 * existia na linha.
 */
@Composable
fun VideoThumb(
    uri: Uri?,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {}
) {
    if (uri == null) {
        fallback()
        return
    }
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) { bitmap = VideoThumbs.load(context, uri) }

    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(6.dp))
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { fallback() }
    }
}
