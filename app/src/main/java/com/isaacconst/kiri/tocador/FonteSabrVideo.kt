package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.tr
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.isaacconst.kiri.yt.Yt
import com.metrolist.innertubex.sabr.ExperimentalSabrApi
import com.metrolist.innertubex.sabr.SabrVideoStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException

/** Em que ponto do áudio o clipe está, em milissegundos: o SABR usa isso para pedir só o que vai tocar logo. */
object RelogioDoClipe {
    @Volatile var posicaoMs = 0L
}

/**
 * Fonte de dados para `kiri-ytv://ID_DO_CLIPE?t=INICIO_EM_MS&c=mp4|webm`: o vídeo do clipe, só imagem, no formato (MP4 ou
 * WebM) que o YouTube entrega pelo SABR em pedaços de cerca de 5 segundos. Entrega o cabeçalho e os pedaços em ordem a partir do
 * ponto [INICIO] e não permite pular: para ir a outro ponto, o app abre outra vez com outro `t`.
 */
@OptIn(UnstableApi::class, ExperimentalSabrApi::class)
class FonteSabrVideo : DataSource {
    class Fabrica : DataSource.Factory {
        override fun createDataSource(): DataSource = FonteSabrVideo()
    }

    companion object {
        const val ESQUEMA = "kiri-ytv"
        private const val MAX_SESSOES = 6
        fun uri(videoId: String, inicioMs: Long, mp4: Boolean): Uri = Uri.parse("$ESQUEMA://$videoId?t=$inicioMs&c=${if (mp4) "mp4" else "webm"}")
        fun inicioDe(uri: Uri): Long = uri.getQueryParameter("t")?.toLongOrNull() ?: 0L
        fun ehMp4(uri: Uri): Boolean = uri.getQueryParameter("c") == "mp4"
    }

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var uri: Uri? = null
    private var canal: Channel<ByteArray>? = null
    private var trabalho: Job? = null
    private var atual: ByteArray? = null
    private var pos = 0

    override fun addTransferListener(transferListener: TransferListener) = Unit

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        // O fluxo só anda para a frente: reabrir no meio (depois de um erro) não tem como.
        if (dataSpec.position != 0L) throw IOException(tr("O vídeo do clipe não permite pular"))
        val id = dataSpec.uri.host ?: throw IOException(tr("Clipe sem ID"))
        val inicio = inicioDe(dataSpec.uri)
        suspend fun sessao() = Extrator.escolherQualidade(checkNotNull(Extrator.resolverVideo(id).sabrVideoBootstrap))
        var bootstrap = try {
            runBlocking { sessao() }
        } catch (e: Exception) {
            throw IOException(tr("Sem vídeo para o clipe"), e)
        }
        val c = Channel<ByteArray>(2)
        canal = c
        trabalho = escopo.launch {
            // Ao começar no meio, o cabeçalho pode chegar depois do primeiro pedaço; ele tem de ir antes de tudo.
            var cabecalho: ByteArray? = null
            var enviouCabecalho = false
            var entregueAteMs = -1L
            var recomecarEm = inicio
            var falhas = 0
            var sessoes = 0
            val abriuEm = System.currentTimeMillis()
            while (true) {
                try {
                    SabrVideoStream(Yt.http, bootstrap, playbackPositionMs = { RelogioDoClipe.posicaoMs }, initialPlayerTimeMs = recomecarEm)
                        .chunks().collect { pedaco ->
                            if (pedaco.isInitialization) {
                                if (cabecalho == null) cabecalho = pedaco.data
                                return@collect
                            }
                            val comeco = pedaco.startMs
                            // Depois de recomeçar, o servidor pode repetir o último pedaço: o que já foi entregue não vai de novo.
                            if (comeco != null && comeco < entregueAteMs - 50) return@collect
                            if (!enviouCabecalho) {
                                c.send(cabecalho ?: throw IOException(tr("Pedaço de vídeo sem cabeçalho")))
                                enviouCabecalho = true
                            }
                            c.send(pedaco.data)
                            if (comeco != null) {
                                entregueAteMs = comeco + (pedaco.durationMs ?: 0)
                                recomecarEm = entregueAteMs
                            }
                            falhas = 0
                        }
                    c.close()
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // Um erro de rede ou do servidor no meio do clipe: o fluxo recomeça no próximo pedaço, sem o player notar.
                    android.util.Log.w("KiriClipe", "O vídeo do clipe falhou (${++falhas}/3) aos ${(System.currentTimeMillis() - abriuEm) / 1000} s: ${e::class.simpleName} ${e.message}")
                    if (!enviouCabecalho) { c.close(e); return@launch }
                    // O YouTube pode exigir comprovação do aparelho no meio do fluxo: uma sessão nova dá mais um trecho.
                    if (falhas >= 2 && sessoes < MAX_SESSOES) {
                        sessoes++; falhas = 0
                        Extrator.esquecerVideo(id)
                        try { bootstrap = sessao() } catch (e2: Exception) { c.close(e2); return@launch }
                        android.util.Log.w("KiriClipe", "Sessão nova do clipe ($sessoes/$MAX_SESSOES)")
                    } else if (falhas >= 3) { c.close(e); return@launch }
                    delay(400L * falhas)
                }
            }
        }
        return C.LENGTH_UNSET.toLong()
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        var a = atual
        if (a == null || pos >= a.size) {
            val r = runBlocking { canal?.receiveCatching() } ?: return C.RESULT_END_OF_INPUT
            if (r.isClosed) {
                val causa = r.exceptionOrNull()
                if (causa != null) throw IOException(tr("O vídeo do clipe parou"), causa)
                return C.RESULT_END_OF_INPUT
            }
            a = r.getOrThrow()
            atual = a
            pos = 0
        }
        val n = minOf(length, a.size - pos)
        System.arraycopy(a, pos, buffer, offset, n)
        pos += n
        return n
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        trabalho?.cancel(); trabalho = null
        canal?.cancel(); canal = null
        atual = null
    }
}
