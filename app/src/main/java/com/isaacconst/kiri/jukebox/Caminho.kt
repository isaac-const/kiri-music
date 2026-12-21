package com.isaacconst.kiri.jukebox

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.min
import kotlin.math.sin

/**
 * A música pronta para o Jukebox: o áudio inteiro (estéreo, intercalado), onde começa cada batida e o mapa de saltos.
 * [batidas] tem uma posição a mais que as batidas: a última marca o fim da última. Tudo em quadros de áudio.
 */
class Pista(
    val taxa: Int,
    val pcm: ShortArray,
    val batidas: IntArray,
    val grafo: Grafo,
    val bpm: Float,
    /** Cor de cada batida: três números entre 0 e 1 (matiz, saturação, brilho) que vêm do timbre. */
    val tons: Array<FloatArray>,
) {
    val quantas get() = batidas.size - 1
    fun tamanho(batida: Int) = batidas[batida + 1] - batidas[batida]
    fun amostra(quadro: Int, canal: Int): Short {
        val i = quadro * 2 + canal
        return if (quadro < 0 || i >= pcm.size) 0 else pcm[i]
    }
}

/**
 * A fila de batidas que vai tocar, sorteada aos poucos: a cada batida há uma chance de saltar para uma parecida,
 * que cresce enquanto não salta (como no Infinite Jukebox). Os saltos têm uma emenda de 20 ms entre o fim "natural"
 * da batida de onde sai e o começo da batida para onde vai. O tempo aqui é virtual: quadros contados da primeira
 * batida tocada, sem fim.
 */
class Caminho(private val pista: Pista, semente: Long = System.nanoTime()) {
    class Seg(val batida: Int, val inicio: Long, val tamanho: Int, val salto: Boolean, val caudaFonte: Int, val emenda: Int)

    private val segs = ArrayList<Seg>()
    private val rng = java.util.Random(semente)
    private val planejadas = IntArray(pista.quantas)
    private var desdeSalto = 0
    private var fim = 0L
    private var contado = 0

    /** Chance de saltar a cada batida com salto possível: começa em [chanceMin] e sobe 0,018 por batida sem saltar, até [chanceMax]. */
    @Volatile var chanceMin = 0.18f
    @Volatile var chanceMax = 0.5f
    /** Depois de um salto, esse tanto de batidas toca em sequência antes de poder saltar de novo. */
    @Volatile var minimoBatidas = 8

    init {
        segs += Seg(0, 0, pista.tamanho(0), false, 0, 0)
        fim = pista.tamanho(0).toLong()
    }

    private fun emendaMs(ms: Int) = pista.taxa * ms / 1000

    /** Escolhe um destino: os mais parecidos e os menos visitados têm mais chance. */
    private fun escolher(arestas: List<Aresta>): Int {
        val menor = arestas.minOf { it.custo }
        val pesos = FloatArray(arestas.size) { exp(-2f * (arestas[it].custo - menor)) / (1f + planejadas[arestas[it].para]).pow(1.5f) }
        var r = rng.nextFloat() * pesos.sum()
        for (i in arestas.indices) { r -= pesos[i]; if (r <= 0) return arestas[i].para }
        return arestas.last().para
    }

    private fun acrescentar() {
        val ultima = segs.last()
        val i = ultima.batida
        val n = pista.quantas
        val g = pista.grafo
        val arestas = g.arestas[i]
        val espera = desdeSalto - minimoBatidas
        val chance = min(chanceMax, chanceMin + 0.018f * max(0, espera))
        var destino = i + 1
        var salto = false
        var emenda = emendaMs(20)
        if (i == g.ultima && arestas.isNotEmpty()) {
            // A última batida que toca: daqui a música volta para trás.
            destino = escolher(arestas); salto = true
        } else if (i + 1 >= n) {
            // O fim da música (só se chega aqui pulando direto para o fim): volta para onde o laço volta, com emenda mais longa.
            salto = true
            destino = if (g.retorno >= 0) g.retorno else n % g.compasso
            emenda = emendaMs(80)
        } else if (arestas.isNotEmpty() && espera >= 0 && rng.nextFloat() < chance) {
            destino = escolher(arestas); salto = true
        }
        desdeSalto = if (salto) 0 else desdeSalto + 1
        planejadas[destino]++
        segs += Seg(destino, fim, pista.tamanho(destino), salto, pista.batidas[i + 1], if (salto) emenda else 0)
        fim += pista.tamanho(destino)
    }

    @Synchronized private fun garantirAte(quadro: Long) { while (fim <= quadro) acrescentar() }

    /** Índice do trecho que contém o [quadro] virtual (já gerado). */
    private fun indiceEm(quadro: Long): Int {
        var a = 0; var b = segs.size - 1
        while (a < b) {
            val meio = (a + b + 1) ushr 1
            if (segs[meio].inicio <= quadro) a = meio else b = meio - 1
        }
        return a
    }

    /** A batida que toca no [quadro] virtual e quanto dela já passou (0 a 1). */
    @Synchronized fun batidaEm(quadro: Long): Pair<Int, Float> {
        garantirAte(quadro)
        val s = segs[indiceEm(quadro)]
        return s.batida to ((quadro - s.inicio).toFloat() / s.tamanho).coerceIn(0f, 1f)
    }

    /** Escreve [n] quadros estéreo a partir do [inicio] virtual em [saida] (tamanho 2n). */
    @Synchronized fun renderizar(inicio: Long, n: Int, saida: ShortArray) {
        garantirAte(inicio + n)
        var f = inicio
        var o = 0
        var idx = indiceEm(f)
        while (o < n) {
            val s = segs[idx]
            val dentro = (f - s.inicio).toInt()
            val q = min(s.tamanho - dentro, n - o)
            val origem = pista.batidas[s.batida] + dentro
            for (k in 0 until q) {
                val pos = dentro + k
                if (s.salto && pos < s.emenda) {
                    // Emenda: some a continuação natural da batida de onde saiu e entra o começo da nova.
                    val t = ((pos + 0.5) / s.emenda) * PI / 2
                    val sai = cos(t).toFloat(); val entra = sin(t).toFloat()
                    for (c in 0..1) {
                        saida[(o + k) * 2 + c] = (pista.amostra(s.caudaFonte + pos, c) * sai + pista.amostra(origem + k, c) * entra).toInt().coerceIn(-32768, 32767).toShort()
                    }
                } else {
                    saida[(o + k) * 2] = pista.amostra(origem + k, 0)
                    saida[(o + k) * 2 + 1] = pista.amostra(origem + k, 1)
                }
            }
            o += q; f += q; idx++
        }
    }

    /**
     * Pedido da pessoa: a batida atual toca até o fim e depois vai para [destino]. O que já estava sorteado
     * depois dela é descartado. Passa o tocador para o começo desse novo trecho ao chamar de novo [renderizar].
     */
    @Synchronized fun saltarPara(quadro: Long, destino: Int) {
        garantirAte(quadro)
        val idx = indiceEm(quadro)
        val s = segs[idx]
        while (segs.size > idx + 1) segs.removeAt(segs.size - 1)
        contado = min(contado, idx + 1)
        val natural = destino == s.batida + 1
        segs += Seg(destino, s.inicio + s.tamanho, pista.tamanho(destino), !natural, pista.batidas[s.batida + 1], if (natural) 0 else emendaMs(20))
        fim = s.inicio + s.tamanho + pista.tamanho(destino)
        desdeSalto = 0
        planejadas[destino]++
    }

    /** Conta, nos vetores de quem chamou, as batidas que já começaram a tocar até [quadro]; devolve quantos saltos foram ouvidos agora. */
    @Synchronized fun contar(quadro: Long, visitas: IntArray): Int {
        garantirAte(quadro)
        var saltos = 0
        while (contado < segs.size && segs[contado].inicio <= quadro) {
            val s = segs[contado]
            visitas[s.batida]++
            if (s.salto) saltos++
            contado++
        }
        return saltos
    }

    /** Os trechos sorteados que começam antes de [ate] (quadros virtuais), em ordem; serve para medir a qualidade dos saltos. */
    @Synchronized internal fun trechos(ate: Long): List<Seg> { garantirAte(ate); return segs.filter { it.inicio < ate } }

    /** Fim, em quadros virtuais, do que já foi sorteado. */
    @Synchronized fun comprimento(): Long = fim
}

/** Cabeçalho WAV de PCM de 16 bits estéreo com [bytes] de áudio (o fluxo do Jukebox "é" um arquivo WAV enorme). */
fun cabecalhoWav(taxa: Int, bytes: Long): ByteArray {
    val b = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    b.put("RIFF".toByteArray()).putInt((36 + bytes).toInt()).put("WAVE".toByteArray())
    b.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(2).putInt(taxa).putInt(taxa * 4).putShort(4).putShort(16)
    b.put("data".toByteArray()).putInt(bytes.toInt())
    return b.array()
}
