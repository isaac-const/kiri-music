package com.isaacconst.kiri.zoeira

import com.isaacconst.kiri.jukebox.Fft
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Uma nota da melodia: onde começa e termina (em segundos), o tom (MIDI) e a força (0 a 1). */
data class Nota(val inicio: Float, val fim: Float, val midi: Int, val forca: Float)

/** O som escolhido, pronto para tocar notas: [periodo] é a distância, em amostras, entre duas ondas dele. */
class Instrumento(val pcm: FloatArray, val taxa: Int, val periodo: Float) {
    val midi: Float = (69 + 12 * ln(taxa / periodo / 440.0) / ln(2.0)).toFloat()
}

/**
 * Refaz a melodia de uma música com um som qualquer: acha a nota mais forte a cada instante e toca o som nesse tom.
 * Não depende do Android, para o mesmo código rodar no aparelho e nos testes.
 */
object Cover {
    private const val JANELA = 2048
    private const val JANELA_FFT = 4096
    private const val PASSO = 512
    private const val MIDI_MIN = 48
    private const val MIDI_MAX = 84
    /** Candidatos de tom: quatro por semitom. */
    private const val C = (MIDI_MAX - MIDI_MIN) * 4 + 1

    /** A melodia principal de um áudio estéreo intercalado. A voz costuma estar no centro, e o que está nos lados sai. */
    fun melodia(pcm: ShortArray, quadros: Int, taxa: Int, aoProgresso: (Float) -> Unit = {}): List<Nota> {
        val fator = max(1, (taxa / 22050.0).roundToInt())
        val ta = taxa.toFloat() / fator
        val n = quadros / fator
        val escala = 1f / (2f * fator * 32768f)
        val total = (n - JANELA) / PASSO + 1
        if (total < 8) return emptyList()

        // Saliência: quanto cada tom aparece no quadro, somando os harmônicos.
        val fft = Fft(JANELA_FFT)
        val hann = FloatArray(JANELA) { (0.5 - 0.5 * cos(2 * PI * it / (JANELA - 1))).toFloat() }
        val re = FloatArray(JANELA_FFT); val im = FloatArray(JANELA_FFT)
        val reL = FloatArray(JANELA_FFT); val imL = FloatArray(JANELA_FFT)
        val mag = FloatArray(JANELA_FFT / 2)
        val bins = FloatArray(C) { (440.0 * 2.0.pow((MIDI_MIN + it / 4.0 - 69) / 12.0) * JANELA_FFT / ta).toFloat() }
        val sal = FloatArray(total * C)
        for (t in 0 until total) {
            re.fill(0f); im.fill(0f); reL.fill(0f); imL.fill(0f)
            for (i in 0 until JANELA) {
                var l = 0; var r = 0
                for (k in 0 until fator) { val q = (t * PASSO + i) * fator + k; l += pcm[q * 2]; r += pcm[q * 2 + 1] }
                re[i] = (l + r) * escala * hann[i]; reL[i] = (l - r) * escala * hann[i]
            }
            fft.transformar(re, im); fft.transformar(reL, imL)
            for (k in mag.indices) mag[k] = sqrt(max(0f, sqrt(re[k] * re[k] + im[k] * im[k]) - sqrt(reL[k] * reL[k] + imL[k] * imL[k])))
            for (c in 0 until C) {
                var s = 0f; var peso = 1f
                for (h in 1..8) {
                    val b = (bins[c] * h).toInt()
                    if (b + 1 >= mag.size) break
                    s += peso * max(mag[b], mag[b + 1])
                    peso *= 0.8f
                }
                sal[t * C + c] = s
            }
            if (t % 200 == 0) aoProgresso(t.toFloat() / total * 0.7f)
        }

        val picos = FloatArray(total) { t -> var m = 0f; for (c in 0 until C) m = max(m, sal[t * C + c]); m }
        val ref = picos.sortedArray()[(total * 0.9).toInt()]
        if (ref <= 0f) return emptyList()

        // Viterbi: o caminho de tons mais forte, sem pular à toa. O estado C é o silêncio.
        val estados = C + 1
        var antes = FloatArray(estados)
        var agora = FloatArray(estados)
        val veio = ByteArray(total * estados)
        fun emissao(t: Int, e: Int) = if (e == C) 0.6f else min(1.5f, sal[t * C + e] / ref)
        for (e in 0 until estados) antes[e] = emissao(0, e)
        for (t in 1 until total) {
            for (e in 0 until estados) {
                var melhor = antes[C] - if (e == C) 0f else 0.15f
                var salto = 127 // 127 = veio do silêncio
                if (e == C) {
                    // Para o silêncio, guarda de que tom veio (deslocado para caber em um byte).
                    for (o in 0 until C) if (antes[o] - 0.15f > melhor) { melhor = antes[o] - 0.15f; salto = o - 72 }
                } else {
                    for (o in max(0, e - 48)..min(C - 1, e + 48)) {
                        val v = antes[o] - min(0.5f, abs(o - e) * 0.012f)
                        if (v > melhor) { melhor = v; salto = o - e }
                    }
                }
                agora[e] = melhor + emissao(t, e)
                veio[t * estados + e] = salto.toByte()
            }
            val troca = antes; antes = agora; agora = troca
            if (t % 200 == 0) aoProgresso(0.7f + t.toFloat() / total * 0.3f)
        }
        val caminho = IntArray(total)
        var e = 0
        for (k in 1 until estados) if (antes[k] > antes[e]) e = k
        for (t in total - 1 downTo 0) {
            caminho[t] = e
            if (t == 0) break
            val salto = veio[t * estados + e].toInt()
            e = when {
                salto == 127 -> C
                e == C -> salto + 72
                else -> e + salto
            }
        }

        // Semitons, com um filtro de mediana para tirar tremidas.
        val cru = IntArray(total) { if (caminho[it] == C) -1 else (MIDI_MIN + caminho[it] / 4f).roundToInt() }
        val tons = IntArray(total) { t -> IntArray(5) { cru[(t + it - 2).coerceIn(0, total - 1)] }.apply { sort() }[2] }
        val forca = FloatArray(total) { if (caminho[it] == C) 0f else sal[it * C + caminho[it]] / ref }

        // Junta quadros iguais em notas; um ataque novo no mesmo tom vira outra nota.
        val seg = PASSO / ta
        val notas = ArrayList<Nota>()
        var ini = 0
        for (t in 1..total) {
            val ataque = t < total && t >= 3 && forca[t] > forca[t - 3] * 1.35f + 0.1f && (t - ini) * seg > 0.16f
            if (t < total && tons[t] == tons[ini] && !ataque) continue
            if (tons[ini] >= 0) {
                var f = 0f
                for (i in ini until t) f += forca[i]
                val nota = Nota(ini * seg, t * seg, tons[ini], (f / (t - ini)).coerceIn(0.4f, 1f))
                val anterior = notas.lastOrNull()
                if (nota.fim - nota.inicio >= 0.085f) notas.add(nota)
                else if (anterior != null && nota.inicio - anterior.fim < seg) notas[notas.size - 1] = anterior.copy(fim = nota.fim)
            }
            ini = t
        }
        return notas
    }

    /** Prepara o som escolhido: tira o silêncio das pontas, fica com até 2 s e mede o tom dele. */
    fun instrumento(mono: FloatArray, taxa: Int): Instrumento? {
        var teto = 0f
        for (v in mono) teto = max(teto, abs(v))
        if (teto < 0.01f) return null
        val ini = mono.indexOfFirst { abs(it) > teto * 0.08f }
        val fim = min(mono.indexOfLast { abs(it) > teto * 0.08f } + 1, ini + taxa * 2)
        if (fim - ini < taxa / 20) return null
        val pcm = FloatArray(fim - ini) { mono[ini + it] / teto * 0.9f }

        // Autocorrelação no trecho mais forte.
        val w = min(pcm.size / 2, taxa / 12)
        var melhorIni = 0; var melhorE = -1f
        var i = 0
        while (i + w * 2 <= pcm.size) {
            var en = 0f
            for (k in i until i + w) en += pcm[k] * pcm[k]
            if (en > melhorE) { melhorE = en; melhorIni = i }
            i += max(1, w / 4)
        }
        val menor = taxa / 600
        val maior = min(taxa / 50, pcm.size - melhorIni - w - 1)
        if (maior <= menor) return Instrumento(pcm, taxa, taxa / 165f)
        val cor = FloatArray(maior + 1)
        for (lag in menor..maior) {
            var ab = 0f; var aa = 0f; var bb = 0f
            for (k in melhorIni until melhorIni + w) { ab += pcm[k] * pcm[k + lag]; aa += pcm[k] * pcm[k]; bb += pcm[k + lag] * pcm[k + lag] }
            cor[lag] = if (aa > 0 && bb > 0) ab / sqrt(aa * bb) else 0f
        }
        var max = 0f
        for (lag in menor..maior) max = max(max, cor[lag])
        // O primeiro pico quase tão bom quanto o melhor, para não ler uma oitava abaixo.
        val lag = (menor + 1 until maior).firstOrNull { cor[it] >= max * 0.9f && cor[it] >= cor[it - 1] && cor[it] >= cor[it + 1] } ?: (taxa / 165)
        return Instrumento(pcm, taxa, lag.toFloat())
    }

    /** Quantos semitons (oitavas inteiras) a melodia anda para ficar no alcance natural do som. */
    fun transposicao(notas: List<Nota>, inst: Instrumento): Int {
        val ordem = notas.sortedBy { it.midi }
        var falta = ordem.sumOf { (it.fim - it.inicio).toDouble() } / 2
        val meio = ordem.firstOrNull { falta -= it.fim - it.inicio; falta <= 0 }?.midi ?: return 0
        return ((inst.midi - meio) / 12f).roundToInt() * 12
    }

    /**
     * O cover: o som tocando cada nota, em estéreo de 16 bits com [quadros] quadros, entregue em pedaços a [aoBloco]
     * (amostras intercaladas e quantas valem), para uma música longa não ocupar a memória duas vezes. Com [fundo]
     * (o áudio original), toca junto o que sobra dele sem a voz: os graves e o que estava nos lados.
     */
    fun montar(notas: List<Nota>, inst: Instrumento, quadros: Int, taxa: Int, fundo: ShortArray?, aoBloco: (ShortArray, Int) -> Unit) {
        val voz = ShortArray(quadros)
        val sobe = transposicao(notas, inst)
        for (nota in notas) tocar(voz, inst, nota, nota.midi + sobe, taxa)
        val bloco = ShortArray(8192 * 2)
        val suave = 1f - exp((-2 * PI * 200 / taxa).toFloat())
        var grave = 0f
        var n = 0
        for (i in 0 until quadros) {
            var l = voz[i] / 32767f * 0.9f; var r = l
            if (fundo != null) {
                val a = fundo[i * 2] / 32768f; val b = fundo[i * 2 + 1] / 32768f
                grave += suave * ((a + b) / 2 - grave)
                val lados = (a - b) / 2
                l += (grave + lados) * 1.3f; r += (grave - lados) * 1.3f
            }
            bloco[n * 2] = curto(l); bloco[n * 2 + 1] = curto(r)
            if (++n == bloco.size / 2) { aoBloco(bloco, n * 2); n = 0 }
        }
        if (n > 0) aoBloco(bloco, n * 2)
    }

    /** Sem estourar: acima de 0,8 o volume é comprimido até no máximo 1. */
    private fun curto(v: Float): Short {
        val a = abs(v)
        val s = if (a <= 0.8f) a else 0.8f + 0.2f * (1 - exp(-(a - 0.8f) / 0.2f))
        return (s * if (v < 0) -32767f else 32767f).toInt().toShort()
    }

    /** Uma nota: o começo do som, o meio repetido enquanto a nota dura e o final dele. */
    private fun tocar(voz: ShortArray, inst: Instrumento, nota: Nota, midi: Int, taxa: Int) {
        val passo = 2f.pow((midi - inst.midi) / 12f) * inst.taxa / taxa
        val de = (nota.inicio * taxa).toInt()
        val quantas = min(((nota.fim - nota.inicio) * taxa).toInt(), voz.size - de)
        if (quantas <= 0) return
        val s = inst.pcm
        val inicioLaco = s.size * 0.2f
        val ondas = ((s.size * 0.75f - inicioLaco) / inst.periodo).toInt()
        val laco = ondas * inst.periodo
        val fimLaco = inicioLaco + laco
        val sobraFinal = (s.size - fimLaco) / passo
        val emenda = min(inst.periodo, laco / 2)
        fun ler(p: Float): Float {
            val i = p.toInt()
            return if (i < 0 || i + 1 >= s.size) 0f else s[i] + (s[i + 1] - s[i]) * (p - i)
        }
        val ataque = taxa / 300
        val saida = taxa / 100
        val ganho = 0.5f + 0.5f * nota.forca
        var p = 0f
        for (k in 0 until quantas) {
            val repete = ondas > 0 && quantas - k > sobraFinal
            var v = ler(p)
            if (repete && p > fimLaco - emenda) {
                val m = ((p - (fimLaco - emenda)) / emenda).coerceIn(0f, 1f)
                v = v * (1 - m) + ler(p - laco) * m
            }
            val envelope = min(1f, min(k.toFloat() / ataque, (quantas - k).toFloat() / saida))
            voz[de + k] = (v * envelope * ganho * 32767f).toInt().coerceIn(-32767, 32767).toShort()
            p += passo
            if (repete && p >= fimLaco) p -= laco
        }
    }
}
