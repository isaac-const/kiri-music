package com.isaacconst.kiri.reconhecer

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class AssinaturaTest {
    /** Tom que pulsa 1,5 vez por segundo: um tom constante não tem "pico" no tempo, e o algoritmo só guarda picos. */
    private fun senoide(hz: Double, segundos: Int) = ShortArray(Assinatura.TAXA_HZ * segundos) {
        val t = it.toDouble() / Assinatura.TAXA_HZ
        (8000 * (0.5 + 0.5 * sin(2 * PI * 1.5 * t)) * sin(2 * PI * hz * t)).toInt().toShort()
    }

    @Test
    fun umTomDe1kHzGeraPicosNaBandaDe520a1450() {
        val r = Assinatura.gerar(senoide(1000.0, 5))
        assertTrue("devia ter picos na banda 520-1450", r.picos[1].isNotEmpty())
        // O bin guarda a frequência em passos de 8000/1024/64 Hz (1000 Hz = 8192).
        assertTrue(r.picos[1].all { kotlin.math.abs(it.bin - 8192) <= 64 })
        // As outras bandas só têm picos do chão de ruído; o mais forte de todos é o do tom.
        val maisForte = r.picos.flatten().maxByOrNull { it.magnitude }!!
        assertTrue("o pico mais forte devia ser o do tom, mas foi o bin ${maisForte.bin}", kotlin.math.abs(maisForte.bin - 8192) <= 64)
    }

    @Test
    fun silencioNaoGeraPicos() {
        assertEquals(0, Assinatura.gerar(ShortArray(Assinatura.TAXA_HZ * 3)).total)
    }

    @Test
    fun oFormatoBinarioTemCabecalhoTamanhosECrcCertos() {
        val r = Assinatura.gerar(senoide(440.0, 4))
        val b = ByteBuffer.wrap(r.bytes()).order(ByteOrder.LITTLE_ENDIAN)
        val bytes = r.bytes()
        assertEquals(0xcafe2580L, b.getInt(0).toLong() and 0xFFFFFFFFL)
        assertEquals(0x94119c00L, b.getInt(12).toLong() and 0xFFFFFFFFL)
        assertEquals(3 shl 27, b.getInt(28))
        assertEquals(bytes.size - 48, b.getInt(8))
        assertEquals(bytes.size - 48, b.getInt(52))
        assertEquals(CRC32().apply { update(bytes, 8, bytes.size - 8) }.value, b.getInt(4).toLong() and 0xFFFFFFFFL)
        assertEquals("o arquivo termina alinhado em 4 bytes", 0, bytes.size % 4)
        assertEquals(0x60030040 + 0, b.getInt(56))   // primeira banda (250-520 Hz), onde está o tom de 440 Hz
    }

    @Test
    fun aUriTemOPrefixoDoShazamEOCorpoDoPedidoTemOsCamposEsperados() {
        val r = Assinatura.gerar(senoide(440.0, 3))
        assertTrue(r.uri().startsWith("data:audio/vnd.shazam.sig;base64,"))
        val corpo = Shazam.corpo(r, 1_731_400_000_000)
        assertTrue(corpo.contains("\"samplems\":3000"))
        assertTrue(corpo.contains("\"timestamp\":1731400000000"))
        assertTrue(corpo.contains("\"timezone\":\"Europe/Paris\""))
    }

    @Test
    fun respostaComTrilhaViraFaixaEsemMatchesNaoAchou() {
        val achou = Shazam.interpretar("""{"matches":[{"id":"1"}],"track":{"title":"Idol","subtitle":"YOASOBI","images":{"coverart":"https://x/y.jpg"}}}""")
        assertEquals(RespostaShazam.Achou(FaixaReconhecida("Idol", "YOASOBI", "https://x/y.jpg")), achou)
        assertEquals(RespostaShazam.NaoAchou, Shazam.interpretar("""{"matches":[],"tagid":"abc"}"""))
        assertTrue(Shazam.interpretar("não é json") is RespostaShazam.Falhou)
    }

    /** Teste manual: KIRI_PCM=arquivo.pcm (s16le, mono, 16 kHz) pergunta ao Shazam de verdade. */
    @Test
    fun integracaoComOShazamComUmTrechoReal() {
        val caminho = System.getenv("KIRI_PCM")
        assumeTrue(caminho != null)
        val bytes = File(caminho!!).readBytes()
        val pcm = ShortArray(bytes.size / 2).also { ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(it) }
        val r = Assinatura.gerar(pcm)
        println("KIRI picos=${r.total} por banda=${r.picos.map { it.size }} bytes=${r.bytes().size}")
        println("KIRI resposta=${Shazam.reconhecer(r)}")
        println("KIRI matches=" + Regex("\"matches\":\\[.*?\\],\"").find(Shazam.ultimaResposta)?.value?.take(400))
    }

    /** Teste manual em lote: KIRI_PCM_DIR=pasta com .pcm; grava "nome -> resultado" em KIRI_SAIDA. */
    @Test
    fun integracaoEmLoteComOShazam() {
        val pasta = System.getenv("KIRI_PCM_DIR")
        assumeTrue(pasta != null)
        val saida = File(System.getenv("KIRI_SAIDA") ?: "/tmp/kiri-ref/resultado_kiri.txt")
        val filtro = System.getenv("KIRI_FILTRO").orEmpty()
        val janela = System.getenv("KIRI_JANELA_S")?.toInt() // só os primeiros N segundos de cada trecho
        val pausa = System.getenv("KIRI_PAUSA_MS")?.toLong() ?: 1200
        val linhas = File(pasta!!).listFiles { f -> f.extension == "pcm" && filtro in f.name }!!.sortedBy { it.name }.map { f ->
            val bytes = f.readBytes()
            val todo = ShortArray(bytes.size / 2).also { ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(it) }
            val pcm = if (janela != null) todo.copyOfRange(0, minOf(todo.size, janela * Assinatura.TAXA_HZ)) else todo
            val r = Assinatura.gerar(pcm)
            val resp = Shazam.reconhecer(r)
            Thread.sleep(pausa)
            val texto = when (resp) {
                is RespostaShazam.Achou -> "${resp.faixa.artista} - ${resp.faixa.titulo}"
                RespostaShazam.NaoAchou -> "NADA"
                is RespostaShazam.Falhou -> "ERRO ${resp.mensagem}"
            }
            println("KIRI ${f.nameWithoutExtension} picos=${r.total} -> $texto")
            "${f.nameWithoutExtension}\t${r.total}\t$texto"
        }
        saida.writeText(linhas.joinToString("\n"))
    }
}
