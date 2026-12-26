package com.isaacconst.kiri.jukebox

import com.isaacconst.kiri.idioma.tr
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.IOException
import java.nio.ByteOrder

/** Áudio já decodificado: estéreo de 16 bits intercalado, na taxa [taxa], com [quadros] quadros (um por amostra de cada canal). */
class AudioDecodificado(val taxa: Int, val pcm: ShortArray, val quadros: Int)

/** Decodifica o arquivo de áudio (m4a, webm/opus, mp3...) com o decodificador do próprio Android. */
object Decodificador {
    /** Músicas mais longas não cabem na memória do app. */
    const val MAX_SEGUNDOS = 9 * 60

    fun decodificar(ctx: Context, origem: String, minSegundos: Int = 10, aoProgresso: (Float) -> Unit): AudioDecodificado {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (origem.startsWith("content://")) ex.setDataSource(ctx, Uri.parse(origem), null)
            else ex.setDataSource(origem.removePrefix("file://"))
            val faixa = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
                ?: throw IOException(tr("Não achei áudio nesse arquivo."))
            val formato = ex.getTrackFormat(faixa)
            val duracaoUs = if (formato.containsKey(MediaFormat.KEY_DURATION)) formato.getLong(MediaFormat.KEY_DURATION) else 0L
            if (duracaoUs > MAX_SEGUNDOS * 1_000_000L) throw IOException(tr("Esse áudio é longo demais (limite de {0} minutos).", MAX_SEGUNDOS / 60))
            ex.selectTrack(faixa)
            codec = MediaCodec.createDecoderByType(formato.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(formato, null, null, 0)
            codec.start()

            var taxa = formato.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var canais = formato.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var float = false
            val estimados = ((duracaoUs / 1_000_000.0 + 3) * taxa).toLong().coerceIn(1L shl 16, MAX_SEGUNDOS * 48_000L + 200_000)
            var pcm = ShortArray((estimados * 2).toInt())
            var quadros = 0
            val info = MediaCodec.BufferInfo()
            var entradaFim = false
            var saidaFim = false
            var parados = 0
            while (!saidaFim) {
                if (!entradaFim) {
                    val i = codec.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val buf = codec.getInputBuffer(i)!!
                        val n = ex.readSampleData(buf, 0)
                        if (n < 0) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); entradaFim = true }
                        else {
                            codec.queueInputBuffer(i, 0, n, ex.sampleTime, 0)
                            if (duracaoUs > 0) aoProgresso((ex.sampleTime.toFloat() / duracaoUs).coerceIn(0f, 1f))
                            ex.advance()
                        }
                    }
                }
                val o = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    o >= 0 -> {
                        parados = 0
                        val saida = codec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder())
                        saida.position(info.offset); saida.limit(info.offset + info.size)
                        val amostras = if (float) info.size / 4 else info.size / 2
                        val q = amostras / canais
                        if ((quadros + q) * 2 > pcm.size) pcm = pcm.copyOf(((quadros + q) * 2 * 1.3).toLong().coerceAtMost(Int.MAX_VALUE.toLong() - 8).toInt())
                        val curtos = if (float) null else saida.asShortBuffer()
                        val reais = if (float) saida.asFloatBuffer() else null
                        for (k in 0 until q) {
                            var esquerda = 0; var direita = 0
                            for (c in 0 until canais) {
                                val v = if (float) (reais!!.get() * 32767f).toInt().coerceIn(-32768, 32767) else curtos!!.get().toInt()
                                if (c == 0) { esquerda = v; direita = v } else if (c == 1) direita = v
                            }
                            pcm[(quadros + k) * 2] = esquerda.toShort(); pcm[(quadros + k) * 2 + 1] = direita.toShort()
                        }
                        quadros += q
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) saidaFim = true
                    }
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val nf = codec.outputFormat
                        taxa = nf.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        canais = nf.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        float = nf.containsKey(MediaFormat.KEY_PCM_ENCODING) && nf.getInteger(MediaFormat.KEY_PCM_ENCODING) == android.media.AudioFormat.ENCODING_PCM_FLOAT
                    }
                    else -> if (entradaFim && ++parados > 300) throw IOException(tr("O decodificador travou."))
                }
            }
            if (quadros == 0 || quadros < taxa * minSegundos) throw IOException(tr("Esse áudio é curto demais."))
            return AudioDecodificado(taxa, pcm, quadros)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            ex.release()
        }
    }
}
