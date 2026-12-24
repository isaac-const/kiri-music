package com.isaacconst.kiri.jukebox

import com.isaacconst.kiri.idioma.tr
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.isaacconst.kiri.dados.Musica
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.io.InterruptedIOException
import kotlin.math.min

/** Em que pé está o Jukebox infinito. */
sealed interface EstadoJukebox {
    data object Ocioso : EstadoJukebox
    class Preparando(val musica: Musica, val etapa: String, val progresso: Float) : EstadoJukebox
    class Pronto(val musica: Musica) : EstadoJukebox
    class Erro(val musica: Musica, val mensagem: String) : EstadoJukebox
}

/**
 * O Jukebox infinito vive aqui: a música analisada, o caminho sorteado e o que a tela mostra. O tocador
 * recebe o Jukebox como se fosse um arquivo WAV muito longo ([FonteJukebox]), que é feito na hora a partir do caminho.
 */
object Jukebox {
    const val ESQUEMA = "kiri-jukebox"
    const val PREFIXO_ID = "jukebox:"
    /** O WAV declara no máximo isto de áudio (cabe no campo de 32 bits do cabeçalho): umas 3 horas. */
    private const val MAX_BYTES = 2_000_000_000L

    private val _estado = MutableStateFlow<EstadoJukebox>(EstadoJukebox.Ocioso)
    val estado = _estado.asStateFlow()

    @Volatile var pista: Pista? = null
        private set
    @Volatile var caminho: Caminho? = null
        private set
    /** Posição do tocador, em milissegundos, que o serviço atualiza; a fonte não gera muito além dela. */
    @Volatile var posicaoMs = 0L
    /** Quantas vezes cada batida já tocou e quantos saltos foram ouvidos. */
    @Volatile var visitas = IntArray(0)
        private set
    @Volatile var saltos = 0
        private set
    /** Muda a cada novo trecho pedido, para o tocador não reaproveitar o que já tinha lido. */
    @Volatile var versao = 0
        private set

    fun definir(estado: EstadoJukebox) { _estado.value = estado }

    fun pronto(m: Musica, p: Pista, frequencia: Int) {
        pista = p
        caminho = Caminho(p).also { aplicar(it, frequencia) }
        visitas = IntArray(p.quantas)
        saltos = 0
        posicaoMs = 0
        versao++
        _estado.value = EstadoJukebox.Pronto(m)
    }

    /** Solta a música da memória (umas dezenas de MB) quando o Jukebox acaba. */
    fun liberar() {
        pista = null; caminho = null; visitas = IntArray(0); saltos = 0
        _estado.value = EstadoJukebox.Ocioso
    }

    /** Frequência de saltos: 0 poucos, 1 normal, 2 muitos. */
    fun frequencia(nivel: Int) { caminho?.let { aplicar(it, nivel) } }

    private fun aplicar(c: Caminho, nivel: Int) {
        when (nivel) {
            0 -> { c.chanceMin = 0.08f; c.chanceMax = 0.25f; c.minimoBatidas = 16 }
            2 -> { c.chanceMin = 0.35f; c.chanceMax = 0.75f; c.minimoBatidas = 4 }
            else -> { c.chanceMin = 0.18f; c.chanceMax = 0.5f; c.minimoBatidas = 8 }
        }
    }

    fun uri(): Uri = Uri.parse("$ESQUEMA://musica?v=$versao")

    /** Batida que toca agora e quanto dela já passou, para a posição [ms] do tocador; também conta as batidas e saltos ouvidos. */
    fun acompanhar(ms: Long): Pair<Int, Float>? {
        val p = pista ?: return null
        val c = caminho ?: return null
        val quadro = ms * p.taxa / 1000
        saltos += c.contar(quadro, visitas)
        return c.batidaEm(quadro)
    }

    /** Vai para [batida] depois do fim da que está tocando em [ms]. Devolve a posição de onde o tocador deve recomeçar. */
    fun saltar(ms: Long, batida: Int): Long? {
        val p = pista ?: return null
        val c = caminho ?: return null
        if (batida !in 0 until p.quantas) return null
        c.saltarPara(ms * p.taxa / 1000, batida)
        versao++
        return ms
    }

    /** Um destino parecido com a batida de [ms], para o botão "saltar agora"; nulo se ela não tem por onde. */
    fun parecidaCom(ms: Long): Int? {
        val p = pista ?: return null
        val c = caminho ?: return null
        val atual = c.batidaEm(ms * p.taxa / 1000).first
        val destinos = p.grafo.arestas[atual].ifEmpty { p.grafo.melhores[atual] }
        return destinos.randomOrNull()?.para
    }

    /** Quantos bytes de áudio o "arquivo" declara. */
    internal fun bytesDeAudio(taxa: Int): Long = (MAX_BYTES / (taxa * 4L)) * (taxa * 4L)
}

/** Serve o Jukebox ao tocador como um WAV: o cabeçalho e depois o áudio, feito sob demanda a partir do [Caminho]. */
@OptIn(UnstableApi::class)
class FonteJukebox : DataSource {
    class Fabrica : DataSource.Factory {
        override fun createDataSource(): DataSource = FonteJukebox()
    }

    private companion object {
        const val CABECALHO = 44
        /** Não gera mais que isso além da posição do tocador: assim um pedido de salto não espera segundos de áudio já pronto. */
        const val ADIANTE_MS = 6_000L
    }

    private var uri: Uri? = null
    private var pos = 0L
    private var restante = 0L
    private var cabecalho = ByteArray(0)
    private var caminho: Caminho? = null
    private var pista: Pista? = null
    private var tmp = ShortArray(0)
    private var bytes = ByteArray(0)

    override fun addTransferListener(transferListener: TransferListener) = Unit

    override fun open(dataSpec: DataSpec): Long {
        val p = Jukebox.pista ?: throw IOException(tr("O Jukebox não está preparado."))
        val c = Jukebox.caminho ?: throw IOException(tr("O Jukebox não está preparado."))
        pista = p; caminho = c
        uri = dataSpec.uri
        val dados = Jukebox.bytesDeAudio(p.taxa)
        cabecalho = cabecalhoWav(p.taxa, dados)
        pos = dataSpec.position
        val total = CABECALHO + dados
        restante = if (dataSpec.length != C.LENGTH_UNSET.toLong()) min(dataSpec.length, total - pos) else total - pos
        return restante
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (restante <= 0) return C.RESULT_END_OF_INPUT
        val quer = min(length.toLong(), restante).toInt()
        var feito = 0
        if (pos < CABECALHO) {
            val n = min(quer.toLong(), CABECALHO - pos).toInt()
            System.arraycopy(cabecalho, pos.toInt(), buffer, offset, n)
            feito = n
        }
        if (feito < quer) {
            val p = pista!!
            val byteAudio = pos + feito - CABECALHO
            val quadro = byteAudio / 4
            val resto = (byteAudio % 4).toInt()
            val falta = quer - feito
            val quadros = (resto + falta + 3) / 4
            esperar(quadro, p.taxa)
            if (tmp.size < quadros * 2) { tmp = ShortArray(quadros * 2); bytes = ByteArray(quadros * 4) }
            caminho!!.renderizar(quadro, quadros, tmp)
            for (i in 0 until quadros * 2) { bytes[2 * i] = tmp[i].toByte(); bytes[2 * i + 1] = (tmp[i].toInt() shr 8).toByte() }
            System.arraycopy(bytes, resto, buffer, offset + feito, falta)
            feito += falta
        }
        pos += feito
        restante -= feito
        return feito
    }

    /** Espera o tocador se aproximar, para o áudio sorteado não ficar muito à frente do que se ouve. */
    private fun esperar(quadro: Long, taxa: Int) {
        val ms = quadro * 1000 / taxa
        try {
            while (ms > Jukebox.posicaoMs + ADIANTE_MS) Thread.sleep(30)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException()
        }
    }

    override fun getUri(): Uri? = uri

    override fun close() { pista = null; caminho = null }
}

/** Escolhe a fonte pelo endereço: `kiri-jukebox://` vai para o Jukebox, o resto para [padrao] (YouTube Music e cache). */
@OptIn(UnstableApi::class)
class RoteadorFonte(private val padrao: DataSource.Factory) : DataSource.Factory {
    override fun createDataSource(): DataSource = Roteado(padrao.createDataSource(), FonteJukebox())

    private class Roteado(private val padrao: DataSource, private val jukebox: DataSource) : DataSource {
        private var atual: DataSource? = null
        override fun addTransferListener(transferListener: TransferListener) { padrao.addTransferListener(transferListener); jukebox.addTransferListener(transferListener) }
        override fun open(dataSpec: DataSpec): Long {
            atual = if (dataSpec.uri.scheme == Jukebox.ESQUEMA) jukebox else padrao
            return atual!!.open(dataSpec)
        }
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = atual!!.read(buffer, offset, length)
        override fun getUri(): Uri? = atual?.uri
        override fun getResponseHeaders(): Map<String, List<String>> = atual?.responseHeaders ?: emptyMap()
        override fun close() { atual?.close(); atual = null }
    }
}
