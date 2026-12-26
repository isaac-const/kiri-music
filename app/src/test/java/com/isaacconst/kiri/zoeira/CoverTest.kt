package com.isaacconst.kiri.zoeira

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverTest {
    private val taxa = 44100
    private fun hz(midi: Float) = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /** Uma "voz" no centro e um acorde só de um lado, que não pode virar melodia. */
    private fun musica(notas: List<Int>, segundos: Float): ShortArray {
        val porNota = (taxa * segundos).toInt()
        val pcm = ShortArray(porNota * notas.size * 2)
        notas.forEachIndexed { n, midi ->
            for (i in 0 until porNota) {
                val t = i.toDouble() / taxa
                val voz = if (i < porNota * 0.9) (1..5).sumOf { h -> sin(2 * PI * hz(midi.toFloat()) * h * t) / h } * 0.25 else 0.0
                val lado = sin(2 * PI * hz(57f) * t) * 0.2
                val q = n * porNota + i
                pcm[q * 2] = ((voz + lado) * 20000).toInt().toShort()
                pcm[q * 2 + 1] = ((voz - lado) * 20000).toInt().toShort()
            }
        }
        return pcm
    }

    @Test
    fun achaAsNotasDaVozNaOrdem() {
        val tocadas = listOf(64, 67, 71, 69, 64, 72)
        val pcm = musica(tocadas, 0.5f)
        val notas = Cover.melodia(pcm, pcm.size / 2, taxa)
        val achadas = notas.filter { it.fim - it.inicio > 0.25f }.map { it.midi }
        assertEquals(tocadas, achadas)
    }

    @Test
    fun oCoverTocaOSomNoTomDaNota() {
        val som = FloatArray(taxa / 3) { (sin(2 * PI * 165.0 * it / taxa) * 0.5).toFloat() }
        val inst = Cover.instrumento(som, taxa)
        assertNotNull(inst)
        assertEquals(52f, inst!!.midi, 0.2f)
        val notas = listOf(Nota(0f, 1.5f, 71, 1f))
        assertEquals(-24, Cover.transposicao(notas, inst))
        val saida = ShortArray(taxa * 4)
        var escritas = 0
        Cover.montar(notas, inst, taxa * 2, taxa, null) { bloco, n -> bloco.copyInto(saida, escritas, 0, n); escritas += n }
        assertEquals(saida.size, escritas)
        // Entre 0,3 s e 1,2 s o som segue tocando (o meio é repetido), no tom 71 menos as oitavas transpostas.
        var cruzou = 0
        var teto = 0
        for (i in (taxa * 0.3).toInt() until (taxa * 1.2).toInt()) {
            if (saida[i * 2] >= 0 && saida[(i - 1) * 2] < 0) cruzou++
            teto = maxOf(teto, saida[i * 2].toInt())
        }
        assertTrue(teto > 5000)
        assertEquals(hz((71 + Cover.transposicao(notas, inst)).toFloat()), cruzou / 0.9, 5.0)
        assertEquals(0, saida[(taxa * 1.8).toInt() * 2].toInt())
    }
}
