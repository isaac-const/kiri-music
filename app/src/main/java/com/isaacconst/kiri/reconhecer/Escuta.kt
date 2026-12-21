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
    const val MAXIMO_S = 16
    private val MARCOS_S = listOf(5, 8, 11, 14)

    // As consultas são pedidos de rede que não dá para interromper; ficam fora do escopo de quem chama
    // para que fechar a tela não espere por elas.
    private val consultas = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun chave(f: FaixaReconhecida) = f.titulo.lowercase() + "|" + f.artista.lowercase()

    @SuppressLint("MissingPermission")
    suspend fun reconhecer(aoNivel: (Float) -> Unit, aoSegundos: (Int) -> Unit, aoProcurando: () -> Unit = {}): RespostaShazam {
        val minimo = AudioRecord.getMinBufferSize(Assinatura.TAXA_HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minimo <= 0) return RespostaShazam.Falhou("Este aparelho não deixou usar o microfone.")
        val gravador = AudioRecord(
            MediaRecorder.AudioSource.MIC, Assinatura.TAXA_HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minimo, Assinatura.TAXA_HZ * 2),
        )
        if (gravador.state != AudioRecord.STATE_INITIALIZED) {
            gravador.release()
            return RespostaShazam.Falhou("Não consegui abrir o microfone. Confira a permissão.")
        }
        val total = Assinatura.TAXA_HZ * MAXIMO_S
        val som = ShortArray(total)
        val travado = Any()
        val respostas = ArrayList<FaixaReconhecida>()
        var falha: RespostaShazam.Falhou? = null
        var decidida: FaixaReconhecida? = null
        val tentativas = ArrayList<Job>()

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
                    var soma = 0.0
                    for (i in 0 until n) soma += bloco[i].toDouble() * bloco[i]
                    aoNivel((sqrt(soma / n) / 6000.0).toFloat().coerceIn(0f, 1f))
                    aoSegundos(gravadas / Assinatura.TAXA_HZ)
                    if (proximoMarco < MARCOS_S.size && gravadas >= MARCOS_S[proximoMarco] * Assinatura.TAXA_HZ) {
                        proximoMarco++
                        // Os últimos 12 segundos, copiados para a análise andar sem travar a gravação.
                        val fim = gravadas
                        val trecho = som.copyOfRange(maxOf(0, fim - 12 * Assinatura.TAXA_HZ), fim)
                        tentativas += consultas.launch {
                            val r = Shazam.reconhecer(Assinatura.gerar(trecho))
                            synchronized(travado) {
                                when (r) {
                                    is RespostaShazam.Achou -> {
                                        respostas += r.faixa
                                        if (respostas.count { chave(it) == chave(r.faixa) } >= 2) decidida = r.faixa
                                    }
                                    is RespostaShazam.Falhou -> falha = r
                                    RespostaShazam.NaoAchou -> {}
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
            when {
                achada != null -> RespostaShazam.Achou(achada)
                falha != null -> falha!!
                else -> RespostaShazam.NaoAchou
            }
        }
    }
}
