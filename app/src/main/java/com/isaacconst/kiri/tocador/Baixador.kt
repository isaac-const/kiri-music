package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.tr
import android.content.Context
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Baixa o áudio de músicas do YouTube Music para a pasta privada do app, em pedaços de 1 MB,
 * junto com a capa. Duas de cada vez, para não travar a internet.
 */
object Baixador {
    private val _progresso = MutableStateFlow<Map<String, Float>>(emptyMap())
    /** Progresso de 0 a 1 de cada download em andamento, por id da música. */
    val progresso = _progresso.asStateFlow()
    private val vagas = Semaphore(2)

    private fun pasta(ctx: Context) = File(ctx.filesDir, "baixadas").apply { mkdirs() }

    suspend fun baixar(ctx: Context, m: Musica): Result<Musica> {
        val video = m.videoId ?: return Result.failure(IllegalArgumentException(tr("Só músicas do YouTube Music")))
        Armazem.baixada(video)?.let { return Result.success(it) }
        if (m.id in _progresso.value) return Result.failure(IllegalStateException(tr("Já está baixando")))
        _progresso.update { it + (m.id to 0f) }
        return try {
            vagas.withPermit { Result.success(baixarAgora(ctx, m, video)) }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _progresso.update { it - m.id }
        }
    }

    private suspend fun baixarAgora(ctx: Context, m: Musica, video: String): Musica = withContext(Dispatchers.IO) {
        val s = Extrator.resolver(video)
        val total = s.contentLengthBytes ?: error(tr("Tamanho desconhecido"))
        val ext = if (s.mimeType?.contains("webm") == true) "webm" else "m4a"
        val destino = File(pasta(ctx), "$video.$ext")
        val parcial = File(pasta(ctx), "$video.part")
        java.io.FileOutputStream(parcial).use { saida ->
            var pos = 0L
            val buf = ByteArray(64 * 1024)
            while (pos < total) {
                val fim = minOf(pos + (1 shl 20), total) - 1
                val con = (URL(s.audioUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000; readTimeout = 20_000
                    s.headers.forEach { (k, v) -> setRequestProperty(k, v) }
                    setRequestProperty("Range", "bytes=$pos-$fim")
                }
                try {
                    if (con.responseCode !in 200..299) error(tr("Resposta {0}", con.responseCode))
                    con.inputStream.use { ent ->
                        while (true) {
                            val n = ent.read(buf)
                            if (n < 0) break
                            saida.write(buf, 0, n)
                            pos += n
                        }
                    }
                } finally {
                    con.disconnect()
                }
                _progresso.update { it + (m.id to pos.toFloat() / total) }
            }
            // Grava no disco antes de marcar como pronta: se o aparelho desligar, não fica um arquivo vazio.
            saida.fd.sync()
        }
        if (parcial.length() != total) { parcial.delete(); error(tr("Download incompleto")) }
        if (!parcial.renameTo(destino)) error(tr("Não deu para salvar o arquivo"))
        // Capa local, para aparecer sem internet.
        val capa = m.capaUrl?.let { url ->
            runCatching {
                val f = File(pasta(ctx), "$video.jpg")
                URL(url).openStream().use { ent -> f.outputStream().use { ent.copyTo(it) } }
                "file://" + f.absolutePath
            }.getOrNull()
        } ?: m.capaUrl
        val pronta = m.copy(arquivo = destino.absolutePath, capaUrl = capa, letra = emptyList())
        Armazem.registrarBaixada(pronta)
        pronta
    }

    suspend fun apagar(ctx: Context, m: Musica) = withContext(Dispatchers.IO) {
        val video = m.videoId ?: return@withContext
        pasta(ctx).listFiles { f -> f.name.startsWith("$video.") }?.forEach { it.delete() }
        Armazem.esquecerBaixada(m.id)
    }

    /** Espaço ocupado pelos downloads, em bytes. */
    fun espaco(ctx: Context): Long = pasta(ctx).listFiles()?.sumOf { it.length() } ?: 0
}
