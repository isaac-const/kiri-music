package com.isaacconst.kiri.jukebox

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Transformada de Fourier rápida (radix-2) de tamanho fixo, na própria CPU. */
internal class Fft(val n: Int) {
    private val cosT = FloatArray(n / 2) { cos(2 * PI * it / n).toFloat() }
    private val sinT = FloatArray(n / 2) { -sin(2 * PI * it / n).toFloat() }
    private val inverso = IntArray(n).also { r ->
        val bits = Integer.numberOfTrailingZeros(n)
        for (i in 0 until n) r[i] = Integer.reverse(i) ushr (32 - bits)
    }

    fun transformar(re: FloatArray, im: FloatArray) {
        for (i in 0 until n) {
            val j = inverso[i]
            if (j > i) { val a = re[i]; re[i] = re[j]; re[j] = a; val b = im[i]; im[i] = im[j]; im[j] = b }
        }
        var tam = 2
        while (tam <= n) {
            val meio = tam / 2
            val passo = n / tam
            var i = 0
            while (i < n) {
                var k = 0
                for (j in i until i + meio) {
                    val tr = re[j + meio] * cosT[k] - im[j + meio] * sinT[k]
                    val ti = re[j + meio] * sinT[k] + im[j + meio] * cosT[k]
                    re[j + meio] = re[j] - tr; im[j + meio] = im[j] - ti
                    re[j] += tr; im[j] += ti
                    k += passo
                }
                i += tam
            }
            tam *= 2
        }
    }
}

/**
 * O que a análise tira da música: onde começa cada batida e como ela soa.
 * [batidas] tem uma posição a mais que as batidas: a última marca o fim da última.
 */
class Analise(
    /** Posição de cada batida, em amostras do áudio analisado (já com a taxa reduzida). */
    val batidas: IntArray,
    /** Timbre de cada batida (12 números, centrados e na mesma escala). */
    val timbre: Array<FloatArray>,
    /** Notas de cada batida (12 classes de altura, vetor de tamanho 1). */
    val notas: Array<FloatArray>,
    /** Volume de cada batida (centrado). */
    val volume: FloatArray,
    val bpm: Float,
) {
    val quantas get() = batidas.size - 1

    companion object {
        const val JANELA = 512
        const val SALTO = 128
        private const val BANDAS = 40
        private const val NOTAS_JANELA = 2048

        /**
         * Acha as batidas do áudio [mono] (taxa [taxa], algo perto de 11 kHz) e mede o timbre e as notas de cada uma.
         * O método é o de Ellis (2007): força de ataque por faixa de frequência, andamento por autocorrelação e
         * as batidas por programação dinâmica. Nulo se não houver ritmo para achar.
         */
        fun de(mono: FloatArray, taxa: Int, aoProgresso: (Float) -> Unit = {}): Analise? {
            if (mono.size < JANELA * 60) return null
            val nf = (mono.size - JANELA) / SALTO + 1
            val fft = Fft(JANELA)
            val hann = FloatArray(JANELA) { (0.5 - 0.5 * cos(2 * PI * it / (JANELA - 1))).toFloat() }
            val filtros = bancoMel(taxa)
            val logMel = Array(nf) { FloatArray(BANDAS) }
            val re = FloatArray(JANELA); val im = FloatArray(JANELA); val pot = FloatArray(JANELA / 2 + 1)
            var maximo = -200f
            for (t in 0 until nf) {
                val o = t * SALTO
                for (k in 0 until JANELA) { re[k] = mono[o + k] * hann[k]; im[k] = 0f }
                fft.transformar(re, im)
                for (k in 0..JANELA / 2) pot[k] = re[k] * re[k] + im[k] * im[k]
                val linha = logMel[t]
                for (b in 0 until BANDAS) {
                    val f = filtros[b]
                    var e = 0f
                    for (q in f.pesos.indices) e += pot[f.ini + q] * f.pesos[q]
                    val db = 10f * log10(max(e, 1e-10f))
                    linha[b] = db
                    if (db > maximo) maximo = db
                }
                if (t % 1024 == 0) aoProgresso(0.4f * t / nf)
            }
            // Sons 80 dB abaixo do mais forte não contam (ruído de fundo).
            val piso = maximo - 80f
            for (linha in logMel) for (b in linha.indices) if (linha[b] < piso) linha[b] = piso

            // Força de ataque: quanto cada faixa subiu em relação ao quadro anterior.
            val ataque = FloatArray(nf)
            for (t in 1 until nf) {
                var s = 0f
                for (b in 0 until BANDAS) { val d = logMel[t][b] - logMel[t - 1][b]; if (d > 0) s += d }
                ataque[t] = s / BANDAS
            }
            val desvio = desvioPadrao(ataque)
            if (desvio < 1e-4) return null
            for (t in 0 until nf) ataque[t] /= desvio.toFloat()
            aoProgresso(0.45f)

            val fps = taxa.toDouble() / SALTO
            val periodo = andamento(ataque, fps) ?: return null
            val quadros = seguirBatidas(ataque, periodo)
            if (quadros.size < 16) return null
            aoProgresso(0.55f)
            val batidas = IntArray(quadros.size) { quadros[it] * SALTO + JANELA / 2 }
            val n = batidas.size - 1

            // Timbre (cepstro das faixas de frequência) e volume de cada batida.
            val timbre = Array(n) { FloatArray(12) }
            val volume = FloatArray(n)
            val dct = Array(13) { j -> FloatArray(BANDAS) { b -> cos(PI * j * (b + 0.5) / BANDAS).toFloat() } }
            for (k in 0 until n) {
                val ini = quadros[k]; val fim = max(quadros[k + 1], ini + 1).coerceAtMost(nf)
                val media = FloatArray(BANDAS)
                for (t in ini until fim) for (b in 0 until BANDAS) media[b] += logMel[t][b]
                val cont = (fim - ini).coerceAtLeast(1)
                for (b in 0 until BANDAS) media[b] /= cont
                for (j in 0..12) {
                    var s = 0f
                    for (b in 0 until BANDAS) s += media[b] * dct[j][b]
                    if (j == 0) volume[k] = s / BANDAS else timbre[k][j - 1] = s / BANDAS
                }
            }
            centrar(timbre); centrar(volume)
            aoProgresso(0.7f)

            // Notas: janelas longas, para separar as notas graves.
            val notas = Array(n) { FloatArray(12) }
            val fftN = Fft(NOTAS_JANELA)
            val hannN = FloatArray(NOTAS_JANELA) { (0.5 - 0.5 * cos(2 * PI * it / (NOTAS_JANELA - 1))).toFloat() }
            val reN = FloatArray(NOTAS_JANELA); val imN = FloatArray(NOTAS_JANELA)
            val classe = IntArray(NOTAS_JANELA / 2) { k ->
                val f = k * taxa.toDouble() / NOTAS_JANELA
                if (f < 100 || f > min(2000.0, taxa * 0.45)) -1 else (((12 * log2(f / 261.6256)).roundToInt() % 12) + 12) % 12
            }
            for (k in 0 until n) {
                for (tercio in 1..2) {
                    val centro = batidas[k] + (batidas[k + 1] - batidas[k]) * tercio / 3
                    val ini = (centro - NOTAS_JANELA / 2).coerceIn(0, mono.size - NOTAS_JANELA)
                    for (q in 0 until NOTAS_JANELA) { reN[q] = mono[ini + q] * hannN[q]; imN[q] = 0f }
                    fftN.transformar(reN, imN)
                    for (q in 1 until NOTAS_JANELA / 2) {
                        val c = classe[q]
                        if (c >= 0) notas[k][c] += sqrt(reN[q] * reN[q] + imN[q] * imN[q])
                    }
                }
                var norma = 0f
                for (c in 0 until 12) { notas[k][c] = sqrt(notas[k][c]); norma += notas[k][c] * notas[k][c] }
                norma = sqrt(norma)
                if (norma > 1e-6f) for (c in 0 until 12) notas[k][c] /= norma
                if (k % 32 == 0) aoProgresso(0.7f + 0.3f * k / n)
            }
            val espacos = IntArray(n) { batidas[it + 1] - batidas[it] }.sorted()
            val bpm = (60.0 * taxa / espacos[espacos.size / 2]).toFloat()
            return Analise(batidas, timbre, notas, volume, bpm)
        }

        private class Faixa(val ini: Int, val pesos: FloatArray)

        /** Faixas de frequência em escala mel (as que o ouvido separa), triangulares, de 50 Hz até perto do limite. */
        private fun bancoMel(taxa: Int): Array<Faixa> {
            fun mel(f: Double) = 2595 * log10(1 + f / 700)
            fun hz(m: Double) = 700 * (10.0.pow(m / 2595) - 1)
            val topo = min(5800.0, taxa * 0.48)
            val pontos = DoubleArray(BANDAS + 2) { hz(mel(50.0) + (mel(topo) - mel(50.0)) * it / (BANDAS + 1)) }
            val larguraBin = taxa.toDouble() / JANELA
            return Array(BANDAS) { b ->
                val a = pontos[b]; val c = pontos[b + 1]; val d = pontos[b + 2]
                val ini = (a / larguraBin).toInt().coerceAtLeast(0)
                val fim = min((d / larguraBin).toInt() + 1, JANELA / 2)
                val pesos = FloatArray((fim - ini).coerceAtLeast(1)) { q ->
                    val f = (ini + q) * larguraBin
                    val w = if (f < c) (f - a) / (c - a) else (d - f) / (d - c)
                    max(0.0, w).toFloat()
                }
                val soma = pesos.sum()
                if (soma > 0) for (q in pesos.indices) pesos[q] /= soma
                Faixa(ini, pesos)
            }
        }

        private fun desvioPadrao(x: FloatArray): Double {
            val m = x.average()
            return sqrt(x.sumOf { (it - m) * (it - m) } / max(1, x.size - 1))
        }

        /** Cada número menos a média de todas as batidas, dividido pelo desvio (todos na mesma escala). */
        private fun centrar(x: Array<FloatArray>) {
            for (j in 0 until x[0].size) {
                val m = x.sumOf { it[j].toDouble() } / x.size
                val d = max(1e-6, sqrt(x.sumOf { (it[j] - m) * (it[j] - m) } / x.size))
                for (v in x) v[j] = ((v[j] - m) / d).toFloat()
            }
        }

        private fun centrar(x: FloatArray) {
            val m = x.average()
            val d = max(1e-6, sqrt(x.sumOf { (it - m) * (it - m) } / x.size))
            for (i in x.indices) x[i] = ((x[i] - m) / d).toFloat()
        }

        /** Distância entre batidas em quadros, pela autocorrelação do ataque, com preferência por volta de 120 BPM. */
        internal fun andamento(ataque: FloatArray, fps: Double): Double? {
            val n = ataque.size
            val media = ataque.average().toFloat()
            val x = FloatArray(n) { ataque[it] - media }
            val menor = (60 * fps / 190).toInt().coerceAtLeast(2)
            val maior = min((60 * fps / 60).toInt(), n / 2)
            if (maior <= menor + 2) return null
            val pontos = DoubleArray(maior + 2)
            for (lag in menor - 1..maior + 1) {
                if (lag < 1 || lag >= n) continue
                var s = 0.0
                for (t in 0 until n - lag) s += x[t] * x[t + lag]
                val bpm = 60 * fps / lag
                pontos[lag] = s / (n - lag) * exp(-0.5 * log2(bpm / 120).pow(2))
            }
            var melhor = menor
            for (lag in menor..maior) if (pontos[lag] > pontos[melhor]) melhor = lag
            if (pontos[melhor] <= 0) return null
            // Interpolação parabólica para não ficar preso ao quadro inteiro.
            val a = pontos[melhor - 1]; val b = pontos[melhor]; val c = pontos[melhor + 1]
            val denom = a - 2 * b + c
            val delta = if (abs(denom) > 1e-12) 0.5 * (a - c) / denom else 0.0
            return melhor + delta.coerceIn(-1.0, 1.0)
        }

        /** Programação dinâmica de Ellis: a melhor fila de quadros, com ataque forte e espaçamento perto de [periodo]. */
        internal fun seguirBatidas(ataque: FloatArray, periodo: Double, rigidez: Double = 100.0): IntArray {
            val n = ataque.size
            val meia = periodo.roundToInt().coerceAtLeast(2)
            val gauss = DoubleArray(2 * meia + 1) { exp(-0.5 * ((it - meia) * 32.0 / periodo).pow(2)) }
            val local = DoubleArray(n)
            for (i in 0 until n) {
                var s = 0.0
                for (k in -meia..meia) { val j = i + k; if (j in 0 until n) s += ataque[j] * gauss[k + meia] }
                local[i] = s
            }
            val ini = -(2 * periodo).roundToInt()
            val fim = -(periodo / 2).roundToInt()
            val tx = DoubleArray(fim - ini + 1) { -rigidez * ln(-(ini + it) / periodo).pow(2) }
            val acum = DoubleArray(n)
            val volta = IntArray(n) { -1 }
            val limiar = 0.01 * local.max()
            var primeira = true
            for (i in 0 until n) {
                var melhorW = 0; var melhor = Double.NEGATIVE_INFINITY
                for (w in tx.indices) {
                    val j = i + ini + w
                    val c = tx[w] + (if (j >= 0) acum[j] else 0.0)
                    if (c > melhor) { melhor = c; melhorW = w }
                }
                acum[i] = local[i] + melhor
                if (primeira && local[i] < limiar) volta[i] = -1
                else { volta[i] = i + ini + melhorW; primeira = false }
            }
            // A última batida é o último pico alto da pontuação acumulada.
            val picos = (1 until n - 1).filter { acum[it] > acum[it - 1] && acum[it] >= acum[it + 1] }
            if (picos.isEmpty()) return IntArray(0)
            val mediana = picos.map { acum[it] }.sorted()[picos.size / 2]
            val ultima = picos.last { acum[it] * 2 > mediana }
            val fila = ArrayList<Int>()
            var q = ultima
            while (q >= 0) { fila += q; q = volta[q] }
            fila.reverse()
            return fila.toIntArray()
        }
    }
}
