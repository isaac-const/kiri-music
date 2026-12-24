package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.txt
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import kotlin.math.ln

/**
 * Equalizador pelo efeito de áudio do próprio Android, preso à sessão de áudio do tocador.
 * As predefinições são curvas em 5 pontos (60 Hz a 14 kHz) espalhadas nas bandas que o aparelho tiver.
 */
object Equalizador {
    private val pontosHz = listOf(60.0, 230.0, 910.0, 3_600.0, 14_000.0)

    /** Ganho em dB em cada um dos 5 pontos. */
    val predefinicoes: Map<String, List<Double>> = linkedMapOf(
        txt("Plano") to listOf(0.0, 0.0, 0.0, 0.0, 0.0),
        txt("Grave forte") to listOf(6.0, 4.0, 0.0, 0.0, 1.0),
        txt("Agudo") to listOf(-1.0, 0.0, 0.0, 3.0, 5.0),
        txt("Voz") to listOf(-2.0, -1.0, 3.0, 4.0, 1.0),
        txt("Pop") to listOf(-1.0, 2.0, 4.0, 2.0, -1.0),
        txt("Rock") to listOf(5.0, 3.0, -1.0, 3.0, 5.0),
        txt("Eletrônica") to listOf(5.0, 3.0, 0.0, 2.0, 4.0),
        txt("Acústico") to listOf(3.0, 1.0, 1.0, 2.0, 3.0),
        txt("Noite") to listOf(2.0, 1.0, 0.0, -2.0, -4.0),
    )

    /** Ganhos em milibéis de [nome] para as [frequenciasHz] do aparelho. */
    fun ganhos(nome: String, frequenciasHz: List<Int>, minMb: Int, maxMb: Int): List<Int> {
        val curva = predefinicoes[nome] ?: return frequenciasHz.map { 0 }
        return frequenciasHz.map { f -> (interpolar(curva, f.toDouble()) * 100).toInt().coerceIn(minMb, maxMb) }
    }

    private fun interpolar(curva: List<Double>, f: Double): Double {
        if (f <= pontosHz.first()) return curva.first()
        if (f >= pontosHz.last()) return curva.last()
        val i = pontosHz.indexOfLast { it <= f }
        val t = (ln(f) - ln(pontosHz[i])) / (ln(pontosHz[i + 1]) - ln(pontosHz[i]))
        return curva[i] + (curva[i + 1] - curva[i]) * t
    }

    private var eq: Equalizer? = null
    private var grave: BassBoost? = null
    private var sessao = 0

    /** Prende os efeitos à sessão [id] e devolve as bandas disponíveis (ou null, se o aparelho não tiver). */
    fun prender(id: Int): InfoEq? {
        if (id == 0) return null // 0 seria a saída geral do aparelho, afetaria outros apps
        if (id == sessao && eq != null) return info()
        soltar()
        sessao = id
        eq = runCatching { Equalizer(0, id) }.getOrNull()
        grave = runCatching { BassBoost(0, id) }.getOrNull()
        return info()
    }

    private fun info(): InfoEq? {
        val e = eq ?: return null
        return runCatching {
            val (min, max) = e.bandLevelRange.let { it[0].toInt() to it[1].toInt() }
            InfoEq((0 until e.numberOfBands).map { e.getCenterFreq(it.toShort()) / 1000 }, min, max, grave?.strengthSupported == true)
        }.getOrNull()
    }

    fun aplicar(ligado: Boolean, bandasMb: List<Int>, forcaGrave: Int) {
        runCatching {
            eq?.let { e ->
                e.enabled = ligado
                if (ligado) bandasMb.take(e.numberOfBands.toInt()).forEachIndexed { i, mb -> e.setBandLevel(i.toShort(), mb.toShort()) }
            }
        }
        runCatching {
            grave?.let { g ->
                g.enabled = ligado && forcaGrave > 0
                if (g.strengthSupported && forcaGrave > 0) g.setStrength(forcaGrave.coerceIn(0, 1000).toShort())
            }
        }
    }

    fun soltar() {
        runCatching { eq?.release() }
        runCatching { grave?.release() }
        eq = null; grave = null; sessao = 0
    }
}
