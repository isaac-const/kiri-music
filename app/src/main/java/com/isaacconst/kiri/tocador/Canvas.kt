package com.isaacconst.kiri.tocador

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.FileDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ClippingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.yt.Clipes
import com.isaacconst.kiri.yt.Yt
import com.metrolist.innertubex.sabr.ExperimentalSabrApi
import com.metrolist.innertubex.sabr.SabrVideoStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

/** O pedaço de clipe guardado no aparelho que o canvas repete; [inicioMs] é o ponto do clipe em que ele começa. */
data class TrechoCanvas(val arquivo: File, val inicioMs: Long)

/**
 * O canvas do player: uns 7 segundos do clipe oficial, sem som, em loop. O trecho é baixado uma vez e toca de um
 * arquivo, então repetir não gasta dados. Músicas sem clipe oficial ficam só com a capa.
 */
object Canvas {
    const val DURACAO_MS = 7_000L
    private const val MAXIMO_DE_TRECHOS = 30
    private val semTrecho = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private fun pasta(ctx: Context) = File(ctx.cacheDir, "canvas").apply { mkdirs() }

    private fun guardado(ctx: Context, videoId: String): TrechoCanvas? =
        pasta(ctx).listFiles()?.firstOrNull { it.name.startsWith("$videoId~") && !it.name.endsWith(".parte") }?.let { f ->
            f.name.substringAfter('~').substringBefore('.').toLongOrNull()?.let { TrechoCanvas(f, it) }
        }

    /** O trecho da música [m], do aparelho ou baixado agora; null se ela não tem clipe ou se o YouTube não entregou. */
    suspend fun preparar(ctx: Context, m: Musica, altura: Int): TrechoCanvas? = withContext(Dispatchers.IO) {
        val video = m.videoId ?: return@withContext null
        guardado(ctx, video)?.let { it.arquivo.setLastModified(System.currentTimeMillis()); return@withContext it }
        if (video in semTrecho) return@withContext null
        try {
            val clipe = Clipes.achar(m)
            if (clipe == null) { semTrecho.add(video); return@withContext null }
            // O YouTube às vezes recusa uma sessão: uma segunda, nova, costuma passar.
            repeat(2) { tentativa ->
                try {
                    return@withContext withTimeout(30_000) { baixar(ctx, video, clipe, m.duracaoMs, altura) }
                } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                    android.util.Log.w("KiriCanvas", "Trecho de $clipe demorou demais (tentativa ${tentativa + 1})")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("KiriCanvas", "Trecho de $clipe falhou (tentativa ${tentativa + 1}): ${e.message}")
                }
                Extrator.esquecerVideo(clipe)
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("KiriCanvas", "Sem canvas para $video: ${e.message}")
            null
        }
    }

    @kotlin.OptIn(ExperimentalSabrApi::class)
    private suspend fun baixar(ctx: Context, video: String, clipe: String, duracaoMs: Long, altura: Int): TrechoCanvas? {
        val b = Extrator.escolherQualidade(checkNotNull(Extrator.resolverVideo(clipe).sabrVideoBootstrap), altura)
        val mp4 = b.selectedVideoMimeType?.contains("mp4", ignoreCase = true) == true
        // Um terço da música costuma cair no primeiro refrão, longe das aberturas com título e créditos.
        val desde = (duracaoMs / 3).coerceIn(0, maxOf(0, duracaoMs - 2 * DURACAO_MS))
        var cabecalho: ByteArray? = null
        val pedacos = ArrayList<ByteArray>()
        var comecoMs: Long? = null
        var juntadoMs = 0L
        SabrVideoStream(Yt.http, b, playbackPositionMs = { desde }, initialPlayerTimeMs = desde).chunks()
            .transformWhile { p ->
                emit(p)
                p.isInitialization || juntadoMs + (p.durationMs ?: 0) < DURACAO_MS
            }
            .collect { p ->
                if (p.isInitialization) { if (cabecalho == null) cabecalho = p.data; return@collect }
                if (comecoMs == null) comecoMs = p.startMs ?: desde
                pedacos.add(p.data)
                juntadoMs += p.durationMs ?: 0
            }
        val inicio = comecoMs ?: return null
        val cab = cabecalho ?: return null
        val destino = File(pasta(ctx), "$video~$inicio.${if (mp4) "mp4" else "webm"}")
        val parte = File(destino.path + ".parte")
        parte.outputStream().use { s -> s.write(cab); pedacos.forEach(s::write) }
        if (!parte.renameTo(destino)) return null
        pasta(ctx).listFiles()?.sortedByDescending { it.lastModified() }?.drop(MAXIMO_DE_TRECHOS)?.forEach { it.delete() }
        return TrechoCanvas(destino, inicio)
    }

    /** Um player só para o trecho: mudo, sem tomar o foco de áudio, repetindo sem parar. */
    @OptIn(UnstableApi::class)
    fun player(ctx: Context, t: TrechoCanvas): ExoPlayer = ExoPlayer.Builder(ctx.applicationContext).build().apply {
        volume = 0f
        trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
        repeatMode = Player.REPEAT_MODE_ONE
        val uri = Uri.fromFile(t.arquivo)
        val fonte = ProgressiveMediaSource.Factory(FileDataSource.Factory(), extratoresDoClipe(t.inicioMs, t.arquivo.name.endsWith(".mp4")))
            .createMediaSource(MediaItem.fromUri(uri))
        setMediaSource(ClippingMediaSource.Builder(fonte).setEndPositionMs(DURACAO_MS).build())
        prepare()
    }
}
