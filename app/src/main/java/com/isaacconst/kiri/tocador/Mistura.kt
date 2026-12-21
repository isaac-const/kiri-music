package com.isaacconst.kiri.tocador

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crossfade. Uns segundos antes do fim da música, um segundo tocador é preparado já com a fila inteira,
 * apontando para a próxima. Na hora da mistura ele vira o tocador da sessão (o app, a notificação e o
 * carro passam a ver a próxima música) e começa a tocar, subindo de volume, enquanto o tocador antigo
 * termina a música descendo até o silêncio e é solto. Nada precisa ser alinhado, porque cada tocador
 * toca a sua música do começo ao fim.
 *
 * A mistura é cancelada, e a música segue normal, se a pessoa pular, buscar ou mexer na fila antes
 * dela começar, ou termina na hora se a pessoa pular durante ela. O tocador novo não passa pelo
 * equalizador até a mistura acabar.
 */
@OptIn(UnstableApi::class)
class Mistura(
    private val principal: () -> ExoPlayer,
    /** Tocador novo, igual ao principal mas sem pedir o foco de áudio (o antigo ainda o tem). */
    private val criarTocador: () -> ExoPlayer,
    /** Põe o tocador novo na sessão e devolve o antigo. */
    private val trocar: (ExoPlayer) -> ExoPlayer,
    /** Com o antigo solto, o novo passa a cuidar do foco de áudio. */
    private val devolverFoco: (ExoPlayer) -> Unit,
    private val escopo: CoroutineScope,
    /** Volume de cada música (igualar volume), sem o fator do timer. */
    private val volumeBase: (String?) -> Float,
    /** Fator do timer de dormir (1 = normal). */
    private val fatorTimer: () -> Float,
) {
    private companion object {
        const val TAG = "KiriMistura"
        const val PASSO_MS = 40L
        /** Quanto antes da hora o tocador novo começa a ser preparado. */
        const val PREPARO_MS = 3_500L
    }

    /** Duração pedida, em milissegundos. */
    @Volatile var duracaoMs = 5_000L
    @Volatile var ligada = false
        set(v) { field = v; if (!v) cancelar("desligada") }

    /** Verdadeiro do preparo até o fim da mistura. */
    @Volatile var ativa = false
        private set

    /** Verdadeiro só enquanto os dois tocam; o volume é todo daqui. */
    @Volatile var misturando = false
        private set

    private var novo: ExoPlayer? = null
    private var antigo: ExoPlayer? = null
    private var tarefa: Job? = null
    private var inicioMs = 0L

    fun iniciar() {
        escopo.launch {
            while (true) {
                delay(250)
                if (ligada && !ativa) verificar()
            }
        }
    }

    private fun verificar() {
        val a = principal()
        if (!a.playWhenReady || a.playbackState != Player.STATE_READY) return
        if (a.repeatMode == Player.REPEAT_MODE_ONE || a.pauseAtEndOfMediaItems) return
        val proximo = a.nextMediaItemIndex
        if (proximo == C.INDEX_UNSET || proximo == a.currentMediaItemIndex) return
        if (a.getMediaItemAt(proximo).mediaId == a.currentMediaItem?.mediaId) return
        val total = a.duration
        if (total == C.TIME_UNSET || total < duracaoMs * 3) return
        val resta = total - a.currentPosition
        // Só começa se der tempo de preparar; se a pessoa buscou para perto do fim, a música acaba normal.
        if (resta > duracaoMs + 500 && resta <= duracaoMs + PREPARO_MS) comecar(a, proximo)
    }

    private fun comecar(a: ExoPlayer, proximo: Int) {
        val atual = a.currentMediaItem ?: return
        val itens = List(a.mediaItemCount) { a.getMediaItemAt(it) }
        val item = itens[proximo]
        ativa = true
        val b = criarTocador()
        novo = b
        b.volume = 0f
        b.playWhenReady = false
        b.repeatMode = a.repeatMode
        b.shuffleModeEnabled = a.shuffleModeEnabled
        b.playbackParameters = a.playbackParameters
        b.skipSilenceEnabled = a.skipSilenceEnabled
        b.setMediaItems(itens, proximo, 0L)
        b.prepare()
        Log.d(TAG, "prepara: ${atual.mediaId} -> ${item.mediaId}, restam ${a.duration - a.currentPosition} ms")
        tarefa = escopo.launch {
            try {
                if (rodar(a, b, atual.mediaId, item.mediaId)) Log.d(TAG, "fim da mistura") else Log.d(TAG, "mistura desistiu")
            } finally {
                terminar()
            }
        }
    }

    private suspend fun rodar(a: ExoPlayer, b: ExoPlayer, idAtual: String, idProximo: String): Boolean {
        // 1) O tocador novo precisa estar pronto antes da hora.
        while (b.playbackState != Player.STATE_READY) {
            delay(40)
            if (b.playerError != null || a.duration - a.currentPosition < duracaoMs - 500) return false
            if (!mesmaFila(a, idAtual, idProximo)) return false
        }
        // 2) Espera a hora de começar a mistura.
        while (a.duration - a.currentPosition > duracaoMs) {
            if (!mesmaFila(a, idAtual, idProximo)) return false
            delay(PASSO_MS)
        }
        val rampa = (a.duration - a.currentPosition).coerceAtLeast(500)
        val baseA = volumeBase(idAtual)
        val baseB = volumeBase(idProximo)
        Log.d(TAG, "mistura começa, rampa de $rampa ms")
        // 3) O tocador novo vira o da sessão e o antigo só termina a música.
        a.pauseAtEndOfMediaItems = true
        b.playWhenReady = a.playWhenReady
        antigo = a
        inicioMs = System.currentTimeMillis()
        misturando = true
        trocar(b)
        while (true) {
            val resta = a.duration - a.currentPosition
            if (a.playbackState == Player.STATE_ENDED || a.duration == C.TIME_UNSET || resta <= PASSO_MS) break
            val p = (1f - resta.toFloat() / rampa).coerceIn(0f, 1f)
            val f = fatorTimer()
            a.volume = baseA * cos(p * PI / 2).toFloat() * f
            b.volume = baseB * sin(p * PI / 2).toFloat() * f
            delay(PASSO_MS)
        }
        return true
    }

    /** A fila ainda é a mesma: a música atual é a de antes e a próxima continua sendo a mesma. */
    private fun mesmaFila(a: ExoPlayer, idAtual: String, idProximo: String): Boolean {
        if (a.currentMediaItem?.mediaId != idAtual) return false
        val n = a.nextMediaItemIndex
        return n != C.INDEX_UNSET && a.getMediaItemAt(n).mediaId == idProximo
    }

    /** Eventos do tocador da sessão. */
    fun aoMudarMusica(razao: Int) {
        if (ativa && razao != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) cancelar("troca da pessoa")
    }

    fun aoBuscar() {
        // O próprio começo da mistura faz o tocador novo reportar o início da música: isso não conta.
        if (ativa && (!misturando || System.currentTimeMillis() - inicioMs > 600)) cancelar("busca da pessoa")
    }

    fun aoPausar(tocando: Boolean) {
        antigo?.playWhenReady = tocando
    }

    fun cancelar(motivo: String) {
        if (!ativa) return
        Log.d(TAG, "cancelada: $motivo")
        tarefa?.cancel()
        terminar()
    }

    /** Solta o que sobrou: se a mistura ainda não tinha começado, o auxiliar; se já tinha, o tocador antigo. */
    private fun terminar() {
        if (!ativa) return
        val b = novo
        val a = antigo
        tarefa = null
        novo = null
        antigo = null
        ativa = false
        misturando = false
        if (a != null) {
            // A mistura tinha começado: o novo é o da sessão e passa a tocar sozinho.
            runCatching { a.stop(); a.release() }
            if (b != null) {
                b.volume = volumeBase(b.currentMediaItem?.mediaId) * fatorTimer()
                devolverFoco(b)
            }
        } else if (b != null) {
            // Ainda não tinha começado: o novo nunca foi para a sessão.
            runCatching { b.stop(); b.release() }
        }
    }

    fun soltar() {
        ligada = false
        tarefa?.cancel()
        runCatching { novo?.release() }
        runCatching { antigo?.release() }
        novo = null; antigo = null; ativa = false; misturando = false
    }
}
