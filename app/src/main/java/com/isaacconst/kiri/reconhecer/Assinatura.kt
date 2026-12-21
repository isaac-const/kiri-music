package com.isaacconst.kiri.reconhecer

import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

/**
 * Impressão digital de áudio no formato que o Shazam entende.
 *
 * É uma tradução para Kotlin do algoritmo do SongRec (https://github.com/marin-m/SongRec, GPL-3.0,
 * por Marin M.), que por sua vez segue o formato descoberto por engenharia reversa do aplicativo do Shazam.
 * A entrada é som mono de 16 kHz com 16 bits; a saída é uma lista de picos de frequência, que nunca
 * guarda a gravação: do som só ficam as frequências mais fortes de cada instante.
 *
 * Só usa a biblioteca padrão do Java, para poder ser testada no computador.
 */
object Assinatura {
    const val TAXA_HZ = 16_000
    private const val BLOCO = 128
    private const val JANELA = 2048
    private const val BINS = 1025
    private const val ANEL = 256

    /** Um pico: em que passada da análise, quão forte e em que frequência (bin vezes 64, com correção). */
    class Pico(val passada: Int, val magnitude: Int, val bin: Int)

    /** Bandas de frequência, na ordem em que vão no arquivo. */
    private val BANDAS = listOf(250..519, 520..1449, 1450..3499, 3500..5500)

    class Resultado(val amostras: Int, val picos: List<List<Pico>>) {
        val total: Int get() = picos.sumOf { it.size }
        fun bytes(): ByteArray = codificar(this)
        fun uri(): String = "data:audio/vnd.shazam.sig;base64," + Base64.getEncoder().encodeToString(bytes())
    }

    /** Janela de Hann de 2048 pontos, como a da tabela do SongRec. */
    private val hann = FloatArray(JANELA) { i -> (0.5 - 0.5 * cos(2 * PI * (i + 1) / (JANELA + 1))).toFloat() }

    // FFT de 2048 pontos (radix 2), com as tabelas feitas uma vez só.
    private val inverso = IntArray(JANELA).also { t ->
        val bits = Integer.numberOfTrailingZeros(JANELA)
        for (i in 0 until JANELA) t[i] = Integer.reverse(i) ushr (32 - bits)
    }
    private val cosT = DoubleArray(JANELA / 2) { cos(2 * PI * it / JANELA) }
    private val sinT = DoubleArray(JANELA / 2) { -sin(2 * PI * it / JANELA) }

    private fun fft(re: DoubleArray, im: DoubleArray) {
        val ordenado = DoubleArray(JANELA)
        for (i in 0 until JANELA) ordenado[inverso[i]] = re[i]
        System.arraycopy(ordenado, 0, re, 0, JANELA)
        java.util.Arrays.fill(im, 0.0)
        var meio = 1
        while (meio < JANELA) {
            val passo = JANELA / (meio * 2)
            var inicio = 0
            while (inicio < JANELA) {
                for (k in 0 until meio) {
                    val c = cosT[k * passo]; val s = sinT[k * passo]
                    val a = inicio + k; val b = a + meio
                    val tr = re[b] * c - im[b] * s
                    val ti = re[b] * s + im[b] * c
                    re[b] = re[a] - tr; im[b] = im[a] - ti
                    re[a] += tr; im[a] += ti
                }
                inicio += meio * 2
            }
            meio *= 2
        }
    }

    /** Gera a assinatura de um trecho de som mono, 16 kHz, 16 bits (o ideal são cerca de 12 segundos). */
    fun gerar(pcm: ShortArray): Resultado {
        val anel = ShortArray(JANELA)
        var indiceAnel = 0
        val saidas = Array(ANEL) { FloatArray(BINS) }
        var indiceSaida = 0
        val espalhadas = Array(ANEL) { FloatArray(BINS) }
        var indiceEsp = 0
        var feitas = 0
        val picos = List(BANDAS.size) { ArrayList<Pico>() }
        val re = DoubleArray(JANELA)
        val im = DoubleArray(JANELA)
        val copia = FloatArray(BINS)

        for (inicio in 0 until pcm.size / BLOCO * BLOCO step BLOCO) {
            // 1. FFT dos últimos 2048 pontos, com a janela de Hann.
            System.arraycopy(pcm, inicio, anel, indiceAnel, BLOCO)
            indiceAnel = (indiceAnel + BLOCO) and (JANELA - 1)
            for (i in 0 until JANELA) re[i] = anel[(i + indiceAnel) and (JANELA - 1)] * hann[i].toDouble()
            fft(re, im)
            val saida = saidas[indiceSaida]
            for (k in 0 until BINS) saida[k] = max(((re[k] * re[k] + im[k] * im[k]) / (1 shl 17)).toFloat(), 1e-10f)
            indiceSaida = (indiceSaida + 1) and (ANEL - 1)

            // 2. Espalha os picos na frequência e no tempo, para só sobrar o que se destaca de verdade.
            val atual = espalhadas[indiceEsp]
            System.arraycopy(saidas[(indiceSaida - 1) and (ANEL - 1)], 0, atual, 0, BINS)
            for (p in 0..1022) atual[p] = max(max(atual[p], atual[p + 1]), atual[p + 2])
            System.arraycopy(atual, 0, copia, 0, BINS)
            for (p in 0 until BINS) for (antes in intArrayOf(1, 3, 6)) {
                val velha = espalhadas[(indiceEsp - antes) and (ANEL - 1)]
                if (copia[p] > velha[p]) velha[p] = copia[p]
            }
            indiceEsp = (indiceEsp + 1) and (ANEL - 1)
            feitas++

            // 3. Procura picos no que está 46 passadas atrás, comparando com os vizinhos.
            if (feitas >= 46) {
                val f46 = saidas[(indiceSaida - 46) and (ANEL - 1)]
                val e49 = espalhadas[(indiceEsp - 49) and (ANEL - 1)]
                for (bin in 10..1014) {
                    if (f46[bin] < 1f / 64f || f46[bin] < e49[bin - 1]) continue
                    var maxVizinho = 0f
                    for (d in VIZINHOS_FREQ) maxVizinho = max(maxVizinho, e49[bin + d])
                    if (f46[bin] <= maxVizinho) continue
                    var maxOutros = maxVizinho
                    for (d in VIZINHOS_TEMPO) maxOutros = max(maxOutros, espalhadas[(indiceEsp + d) and (ANEL - 1)][bin - 1])
                    if (f46[bin] <= maxOutros) continue

                    val mag = magnitude(f46[bin]); val antes = magnitude(f46[bin - 1]); val depois = magnitude(f46[bin + 1])
                    val variacao1 = mag * 2f - antes - depois
                    val variacao2 = (depois - antes) * 32f / variacao1
                    // O ajuste fino da frequência só soma quando é positivo (como no aplicativo original).
                    val ajuste = if (variacao2.isNaN()) 0 else variacao2.coerceIn(0f, 65535f).toInt()
                    val binCorrigido = (bin * 64 + ajuste) and 0xFFFF
                    val hz = (binCorrigido * (16000f / 2f / 1024f / 64f)).toInt()
                    val banda = BANDAS.indexOfFirst { hz in it }
                    if (banda < 0) continue
                    picos[banda] += Pico(feitas - 46, mag.coerceIn(0f, 65535f).toInt(), binCorrigido)
                }
            }
        }
        return Resultado(pcm.size, picos)
    }

    private fun magnitude(x: Float): Float = max(ln(x.toDouble()).toFloat(), 1f / 64f) * 1477.3f + 6144f

    private val VIZINHOS_FREQ = intArrayOf(-10, -7, -4, -3, 1, 2, 5, 8)
    private val VIZINHOS_TEMPO = intArrayOf(-53, -45, 165, 172, 179, 186, 193, 200, 214, 221, 228, 235, 242, 249)

    // ---------- Formato binário ----------

    private fun ByteArrayOutputStream.u32(v: Long) { for (i in 0 until 4) write(((v ushr (8 * i)) and 0xFF).toInt()) }
    private fun ByteArrayOutputStream.u16(v: Int) { write(v and 0xFF); write((v ushr 8) and 0xFF) }

    private fun codificar(r: Resultado): ByteArray {
        val corpo = ByteArrayOutputStream()
        corpo.u32(0xcafe2580L)                 // magia
        corpo.u32(0)                           // crc32 (depois)
        corpo.u32(0)                           // tamanho sem o cabeçalho (depois)
        corpo.u32(0x94119c00L)                 // magia 2
        corpo.u32(0); corpo.u32(0); corpo.u32(0)
        corpo.u32(3L shl 27)                   // taxa de 16 kHz
        corpo.u32(0); corpo.u32(0)
        corpo.u32(r.amostras + (TAXA_HZ * 0.24f).toLong())
        corpo.u32((15L shl 19) + 0x40000)
        corpo.u32(0x40000000L)
        corpo.u32(0)                           // tamanho sem o cabeçalho (depois)
        r.picos.forEachIndexed { banda, lista ->
            if (lista.isEmpty()) return@forEachIndexed
            val dados = ByteArrayOutputStream()
            var passada = 0
            for (p in lista) {
                if (p.passada - passada >= 255) { dados.write(0xFF); dados.u32(p.passada.toLong()); passada = p.passada }
                dados.write(p.passada - passada)
                dados.u16(p.magnitude); dados.u16(p.bin)
                passada = p.passada
            }
            val bytes = dados.toByteArray()
            corpo.u32(0x60030040L + banda)
            corpo.u32(bytes.size.toLong())
            corpo.write(bytes)
            repeat((4 - bytes.size % 4) % 4) { corpo.write(0) }
        }
        val saida = corpo.toByteArray()
        fun grava(pos: Int, v: Long) { for (i in 0 until 4) saida[pos + i] = ((v ushr (8 * i)) and 0xFF).toByte() }
        grava(8, (saida.size - 48).toLong())
        grava(52, (saida.size - 48).toLong())
        val crc = CRC32().apply { update(saida, 8, saida.size - 8) }
        grava(4, crc.value)
        return saida
    }
}
