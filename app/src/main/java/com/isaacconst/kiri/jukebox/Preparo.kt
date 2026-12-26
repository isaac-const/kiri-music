package com.isaacconst.kiri.jukebox

import com.isaacconst.kiri.idioma.tr
import android.content.Context
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.tocador.Extrator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

/** Tudo o que falta entre "quero o Jukebox desta música" e ter a música analisada e pronta para tocar. */
object Preparo {
    /** Pega o áudio (baixado, do aparelho ou do YouTube Music), decodifica, acha as batidas e monta o mapa de saltos. */
    suspend fun preparar(ctx: Context, m: Musica, aoAvancar: (String, Float) -> Unit): Pista = withContext(Dispatchers.Default) {
        val trabalho = coroutineContext
        // Cancelado no meio da decodificação ou da análise, o trabalho para aqui em vez de voltar a avisar o progresso.
        val aoEtapa = { etapa: String, p: Float -> trabalho.ensureActive(); aoAvancar(etapa, p) }
        var temporario: File? = null
        try {
            val origem = Armazem.baixada(m.videoId)?.arquivo ?: m.arquivo ?: run {
                aoEtapa(tr("Baixando o áudio"), 0f)
                val f = baixar(ctx, m.videoId ?: throw IOException(tr("Só músicas do YouTube Music ou do aparelho.")), "jukebox") { aoEtapa(tr("Baixando o áudio"), it * 0.25f) }
                temporario = f
                f.absolutePath
            }
            coroutineContext.ensureActive()
            val audio = withContext(Dispatchers.IO) { Decodificador.decodificar(ctx, origem) { aoEtapa(tr("Lendo o áudio"), 0.25f + it * 0.25f) } }
            temporario?.delete(); temporario = null
            coroutineContext.ensureActive()
            pistaDe(audio, aoEtapa)
        } finally {
            temporario?.delete()
        }
    }

    /** Baixa o áudio do YouTube Music para uma pasta temporária (some depois da análise). */
    internal suspend fun baixar(ctx: Context, video: String, emPasta: String, aoProgresso: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val s = Extrator.resolver(video)
        val total = s.contentLengthBytes ?: throw IOException(tr("Tamanho do áudio desconhecido."))
        val pasta = File(ctx.cacheDir, emPasta).apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val destino = File(pasta, "$video.${if (s.mimeType?.contains("webm") == true) "webm" else "m4a"}")
        destino.outputStream().use { saida ->
            var pos = 0L
            val buf = ByteArray(64 * 1024)
            while (pos < total) {
                coroutineContext.ensureActive()
                val fim = minOf(pos + (1 shl 20), total) - 1
                val con = (URL(s.audioUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000; readTimeout = 20_000
                    s.headers.forEach { (k, v) -> setRequestProperty(k, v) }
                    setRequestProperty("Range", "bytes=$pos-$fim")
                }
                try {
                    if (con.responseCode !in 200..299) throw IOException(tr("O YouTube Music recusou o áudio ({0}).", con.responseCode))
                    con.inputStream.use { ent ->
                        while (true) { val n = ent.read(buf); if (n < 0) break; saida.write(buf, 0, n); pos += n }
                    }
                } finally { con.disconnect() }
                aoProgresso(pos.toFloat() / total)
            }
        }
        destino
    }
}

/**
 * Do áudio decodificado à música pronta: acha as batidas e monta o mapa de saltos. Não depende do Android, para o
 * mesmo código rodar no aparelho e nos testes.
 */
internal fun pistaDe(audio: AudioDecodificado, aoEtapa: (String, Float) -> Unit = { _, _ -> }): Pista {
    aoEtapa(tr("Procurando as batidas"), 0.5f)
    val fator = max(1, (audio.taxa / 11025.0).roundToInt())
    val mono = FloatArray(audio.quadros / fator) { j ->
        var s = 0
        val base = j * fator
        for (k in 0 until fator) s += audio.pcm[(base + k) * 2] + audio.pcm[(base + k) * 2 + 1]
        s / (2f * fator * 32768f)
    }
    val analise = Analise.de(mono, audio.taxa / fator) { aoEtapa(tr("Procurando as batidas"), 0.5f + it * 0.4f) }
        ?: throw IOException(tr("Não achei um ritmo nessa música para usar no Jukebox."))
    aoEtapa(tr("Montando os saltos"), 0.92f)
    val grafo = Grafo.montar(analise)
    if (grafo.total == 0) throw IOException(tr("Essa música não tem trechos parecidos o bastante para saltar sem se notar."))
    // Posições em quadros do áudio original; a última marca o fim da última batida.
    val batidas = IntArray(analise.batidas.size) { (analise.batidas[it].toLong() * fator).coerceAtMost(audio.quadros.toLong() - 1).toInt() }
    for (i in 1 until batidas.size) if (batidas[i] <= batidas[i - 1]) batidas[i] = batidas[i - 1] + 1
    return Pista(audio.taxa, audio.pcm, batidas, grafo, analise.bpm, tons(analise))
}

/** Matiz pelo "ângulo" dos dois primeiros números do timbre, saturação pelo terceiro: sons parecidos têm cores parecidas. */
private fun tons(a: Analise): Array<FloatArray> = Array(a.quantas) { i ->
    val t = a.timbre[i]
    val matiz = ((atan2(t[1], t[0]) / (2 * Math.PI) + 1) % 1).toFloat()
    val sat = (0.45f + 0.35f / (1f + exp(-t[2]))).coerceIn(0.4f, 0.85f)
    floatArrayOf(matiz, sat, 0f)
}
