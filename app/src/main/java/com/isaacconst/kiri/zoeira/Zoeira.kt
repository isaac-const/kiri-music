package com.isaacconst.kiri.zoeira

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.jukebox.Decodificador
import com.isaacconst.kiri.jukebox.Jukebox
import com.isaacconst.kiri.jukebox.Preparo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

sealed interface EstadoZoeira {
    val musica: Musica

    /** [som] é o nome do arquivo escolhido da última vez, se houver. */
    data class Escolhendo(override val musica: Musica, val som: String?) : EstadoZoeira
    data class Fazendo(override val musica: Musica, val etapa: String, val progresso: Float) : EstadoZoeira
}

class CoverPronto(val arquivo: File, val duracaoMs: Long)

/** O "cover com outro som" no aparelho: guarda o som escolhido e gera o arquivo do cover. */
object Zoeira {
    const val PREFIXO_ID = "zoeira:"

    /** O id da música por trás de um item do Jukebox ou de um cover. */
    fun idDeVerdade(id: String) = id.removePrefix(Jukebox.PREFIXO_ID).removePrefix(PREFIXO_ID)

    private fun pastaDoSom(ctx: Context) = File(ctx.filesDir, "zoeira")

    fun som(ctx: Context): File? = pastaDoSom(ctx).listFiles()?.firstOrNull { it.isFile }

    /** Copia o som escolhido para dentro do app, para ele continuar valendo depois. Só um é guardado. */
    suspend fun guardarSom(ctx: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        val nome = ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?.substringAfterLast('/')?.takeLast(80)?.takeIf { it.isNotBlank() && it != "." && it != ".." } ?: "som"
        val temporario = File(ctx.cacheDir, "som-novo")
        try {
            ctx.contentResolver.openInputStream(uri)!!.use { entrada ->
                temporario.outputStream().use { saida ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > 20_000_000) throw IOException()
                        saida.write(buf, 0, n)
                    }
                }
            }
            // Só troca o som guardado se o novo abrir.
            instrumentoDe(ctx, temporario)
            pastaDoSom(ctx).apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            File(pastaDoSom(ctx), nome).also { temporario.copyTo(it, overwrite = true) }
        } finally {
            temporario.delete()
        }
    }

    private fun instrumentoDe(ctx: Context, arquivo: File): Instrumento {
        val a = Decodificador.decodificar(ctx, arquivo.absolutePath, minSegundos = 0) {}
        val mono = FloatArray(a.quadros) { (a.pcm[it * 2] + a.pcm[it * 2 + 1]) / 65536f }
        return Cover.instrumento(mono, a.taxa) ?: throw IOException(tr("Esse som está em silêncio ou é curto demais."))
    }

    /** Pega o áudio da música, acha a melodia e grava o cover num arquivo WAV (só o último fica guardado). */
    suspend fun fazer(ctx: Context, m: Musica, comMusica: Boolean, aoAvancar: (String, Float) -> Unit): CoverPronto = withContext(Dispatchers.Default) {
        val trabalho = coroutineContext
        // Cancelado no meio da decodificação ou da análise, o trabalho para aqui em vez de reabrir a janela.
        val aoEtapa = { etapa: String, p: Float -> trabalho.ensureActive(); aoAvancar(etapa, p) }
        var baixado: File? = null
        try {
            val inst = withContext(Dispatchers.IO) { instrumentoDe(ctx, som(ctx) ?: throw IOException(tr("Não deu para abrir esse som."))) }
            val origem = Armazem.baixada(m.videoId)?.arquivo ?: m.arquivo ?: run {
                aoEtapa(tr("Baixando o áudio"), 0f)
                val f = Preparo.baixar(ctx, m.videoId ?: throw IOException(tr("Só músicas do YouTube Music ou do aparelho.")), "zoeira-baixado") { aoEtapa(tr("Baixando o áudio"), it * 0.25f) }
                baixado = f
                f.absolutePath
            }
            val audio = withContext(Dispatchers.IO) { Decodificador.decodificar(ctx, origem) { aoEtapa(tr("Lendo o áudio"), 0.25f + it * 0.2f) } }
            baixado?.delete(); baixado = null
            val notas = Cover.melodia(audio.pcm, audio.quadros, audio.taxa) { aoEtapa(tr("Procurando a melodia"), 0.45f + it * 0.45f) }
            if (notas.isEmpty()) throw IOException(tr("Não achei uma melodia nessa música."))
            aoEtapa(tr("Tocando o seu som"), 0.92f)
            val pasta = File(ctx.cacheDir, "zoeira").apply { mkdirs() }
            // O nome muda a cada vez para o tocador não reaproveitar o cover anterior.
            val destino = File(pasta, "cover-${System.currentTimeMillis()}.wav")
            destino.outputStream().buffered().use { saida ->
                saida.write(cabecalhoWav(audio.taxa, audio.quadros))
                val bytes = ByteBuffer.allocate(8192 * 4).order(ByteOrder.LITTLE_ENDIAN)
                Cover.montar(notas, inst, audio.quadros, audio.taxa, audio.pcm.takeIf { comMusica }) { bloco, n ->
                    trabalho.ensureActive()
                    bytes.clear()
                    bytes.asShortBuffer().put(bloco, 0, n)
                    saida.write(bytes.array(), 0, n * 2)
                }
            }
            // O cover anterior só sai depois que o novo está inteiro.
            pasta.listFiles()?.filter { it != destino }?.forEach { it.delete() }
            CoverPronto(destino, audio.quadros * 1000L / audio.taxa)
        } finally {
            baixado?.delete()
        }
    }

    /** Cabeçalho de um WAV estéreo de 16 bits. */
    private fun cabecalhoWav(taxa: Int, quadros: Int): ByteArray {
        val dados = quadros * 4
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + dados); put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(2); putInt(taxa); putInt(taxa * 4); putShort(4); putShort(16)
            put("data".toByteArray()); putInt(dados)
        }.array()
    }
}
