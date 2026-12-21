package com.isaacconst.kiri.reconhecer

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ouve o microfone e pergunta ao Shazam que música está tocando.
 *
 * A gravação fica só na memória: dela se tira a [Assinatura] (as frequências mais fortes), que é o que
 * vai para a internet, e o áudio é descartado ao fim. Tenta de novo a cada poucos segundos com mais
 * som e, quando duas tentativas dão a mesma música, para na hora: um trecho curto às vezes acerta a
 * música errada, e a repetição filtra isso.
 */
object Escuta {
    const val MAXIMO_S = 20
    private val MARCOS_S = listOf(4, 7, 10, 13, 16, 19)

    /** O que aconteceu na escuta, para dizer à pessoa por que não achou (microfone mudo, som baixo, rede...). */
    data class Diagnostico(
        val segundos: Int, val nivelMedio: Float, val nivelPico: Float,
        val consultas: Int, val semResultado: Int, val falhas: Int,
    ) {
        val mudo get() = nivelPico < 0.01f
        val baixo get() = nivelMedio < 0.03f
    }

    data class Escutou(val resposta: RespostaShazam, val diagnostico: Diagnostico)

    // As consultas são pedidos de rede que não dá para interromper; ficam fora do escopo de quem chama
    // para que fechar a tela não espere por elas.
    private val consultas = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun chave(f: FaixaReconhecida) = f.titulo.lowercase() + "|" + f.artista.lowercase()

    @SuppressLint("MissingPermission")
    suspend fun reconhecer(aoNivel: (Float) -> Unit, aoSegundos: (Int) -> Unit, aoProcurando: () -> Unit = {}): Escutou {
        val nada = Diagnostico(0, 0f, 0f, 0, 0, 0)
        val minimo = AudioRecord.getMinBufferSize(Assinatura.TAXA_HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minimo <= 0) return Escutou(RespostaShazam.Falhou("Este aparelho não deixou usar o microfone."), nada)
        val gravador = AudioRecord(
            MediaRecorder.AudioSource.MIC, Assinatura.TAXA_HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minimo, Assinatura.TAXA_HZ * 2),
        )
        if (gravador.state != AudioRecord.STATE_INITIALIZED) {
            gravador.release()
            return Escutou(RespostaShazam.Falhou("Não consegui abrir o microfone. Confira a permissão."), nada)
        }
        val total = Assinatura.TAXA_HZ * MAXIMO_S
        val som = ShortArray(total)
        val travado = Any()
        val respostas = ArrayList<FaixaReconhecida>()
        var falha: RespostaShazam.Falhou? = null
        var decidida: FaixaReconhecida? = null
        val tentativas = ArrayList<Job>()
        var somaNivel = 0.0
        var blocos = 0
        var pico = 0f
        var pedidos = 0
        var gravadasTotal = 0
        var vazias = 0
        var falhas = 0

        try {
            gravador.startRecording()
            val bloco = ShortArray(Assinatura.TAXA_HZ / 10)
            var gravadas = 0
            var proximoMarco = 0
            withContext(Dispatchers.IO) {
                while (gravadas < total && synchronized(travado) { decidida } == null) {
                    ensureActive()
                    val n = gravador.read(bloco, 0, minOf(bloco.size, total - gravadas))
                    if (n <= 0) break
                    System.arraycopy(bloco, 0, som, gravadas, n)
                    gravadas += n
                    gravadasTotal = gravadas
                    var soma = 0.0
                    for (i in 0 until n) soma += bloco[i].toDouble() * bloco[i]
                    val nivel = (sqrt(soma / n) / 6000.0).toFloat().coerceIn(0f, 1f)
                    somaNivel += nivel; blocos++; pico = maxOf(pico, nivel)
                    aoNivel(nivel)
                    aoSegundos(gravadas / Assinatura.TAXA_HZ)
                    if (proximoMarco < MARCOS_S.size && gravadas >= MARCOS_S[proximoMarco] * Assinatura.TAXA_HZ) {
                        proximoMarco++
                        // Os últimos 12 segundos, copiados para a análise andar sem travar a gravação.
                        val fim = gravadas
                        val trecho = som.copyOfRange(maxOf(0, fim - 12 * Assinatura.TAXA_HZ), fim)
                        pedidos++
                        tentativas += consultas.launch {
                            val r = Shazam.reconhecer(Assinatura.gerar(trecho))
                            synchronized(travado) {
                                when (r) {
                                    is RespostaShazam.Achou -> {
                                        respostas += r.faixa
                                        if (respostas.count { chave(it) == chave(r.faixa) } >= 2) decidida = r.faixa
                                    }
                                    is RespostaShazam.Falhou -> { falha = r; falhas++ }
                                    RespostaShazam.NaoAchou -> vazias++
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            runCatching { gravador.stop() }
            gravador.release()
            java.util.Arrays.fill(som, 0) // o áudio não fica na memória depois de analisado
            aoNivel(0f)
        }
        aoProcurando()
        // Com duas respostas iguais as consultas que sobraram não fazem falta; senão, espera todas.
        if (synchronized(travado) { decidida } == null) tentativas.joinAll()
        return synchronized(travado) {
            val achada = decidida ?: respostas.groupingBy { chave(it) }.eachCount().maxByOrNull { it.value }
                ?.let { melhor -> respostas.last { chave(it) == melhor.key } }
            val resposta = when {
                achada != null -> RespostaShazam.Achou(achada)
                // Se alguma consulta foi respondida ("não achei"), a falha de outra não muda o resultado.
                falha != null && vazias == 0 -> falha!!
                else -> RespostaShazam.NaoAchou
            }
            Escutou(resposta, Diagnostico(gravadasTotal / Assinatura.TAXA_HZ, if (blocos == 0) 0f else (somaNivel / blocos).toFloat(), pico, pedidos, vazias, falhas))
        }
    }
}
