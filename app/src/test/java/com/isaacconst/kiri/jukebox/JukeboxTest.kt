package com.isaacconst.kiri.jukebox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class JukeboxTest {
    private val taxa = 11025

    /** 60 s de bateria e acordes a 120 BPM: bumbo, chimbal, caixa, chimbal; dois acordes que se alternam a cada 2 compassos. */
    private fun musica(segundos: Int = 60): FloatArray {
        val x = FloatArray(taxa * segundos)
        val rng = Random(7)
        val batida = taxa / 2.0
        var k = 0
        while (true) {
            val ini = (k * batida).toInt()
            if (ini + taxa / 2 >= x.size) break
            val tipo = k % 4
            val acorde = if ((k / 8) % 2 == 0) doubleArrayOf(220.0, 277.2, 329.6) else doubleArrayOf(293.7, 370.0, 440.0)
            for (i in 0 until (batida * 0.9).toInt()) {
                val t = i.toDouble() / taxa
                var v = 0.0
                when (tipo) {
                    0 -> v = sin(2 * PI * 70 * t) * exp(-t * 25) * 0.9
                    2 -> v = (rng.nextDouble() * 2 - 1) * exp(-t * 18) * 0.7
                    else -> v = (rng.nextDouble() * 2 - 1) * exp(-t * 60) * 0.35
                }
                for (f in acorde) v += sin(2 * PI * f * t) * 0.12
                x[ini + i] += v.toFloat()
            }
            k++
        }
        return x
    }

    private fun pista(a: Analise, g: Grafo, mono: FloatArray): Pista {
        val pcm = ShortArray(mono.size * 2)
        for (i in mono.indices) { val s = (mono[i] * 20000).toInt().toShort(); pcm[2 * i] = s; pcm[2 * i + 1] = s }
        return Pista(taxa, pcm, a.batidas, g, a.bpm, Array(a.quantas) { floatArrayOf(0f, 0f, 0f) })
    }

    /** Uma música de mentira sem áudio: o som de cada batida vem de uma curva ([curva] de 0 a 1), que vira timbre. */
    private fun analiseDeCurva(curva: (Int) -> Double, n: Int): Analise {
        val timbre = Array(n) { i -> FloatArray(12).also { it[0] = (4 * curva(i)).toFloat() } }
        val notas = Array(n) { FloatArray(12).also { it[0] = 1f } }
        return Analise(IntArray(n + 1) { it * 5000 }, timbre, notas, FloatArray(n), 120f)
    }

    private fun triangulo(i: Int, periodo: Int): Double { val f = (i % periodo).toDouble() / periodo; return if (f < 0.5) 2 * f else 2 - 2 * f }

    /** 64 batidas de um trecho que sobe e desce a cada 16 e depois 60 de outro que sobe e desce a cada 12. */
    private fun doisTrechos(i: Int) = if (i < 64) triangulo(i, 16) else 0.2 + 0.6 * triangulo(i - 64, 12)

    @Test
    fun saltosSoLigamTrechosQueSeRepetemDosDoisLados() {
        val g = Grafo.montar(analiseDeCurva(::doisTrechos, 124))
        assertTrue("sem saltos", g.total > 0)
        for (lista in g.arestas) for (e in lista) {
            // As batidas isoladas dos dois trechos se parecem em alguns pontos, mas o redor não: só se liga um trecho ao
            // outro onde um deles de fato continua no outro (o fim do primeiro vai para o começo do segundo).
            assertTrue("salto ${e.de} para ${e.para}", (e.de < 64) == (e.para < 64) || e.para == 64 || e.de == 63)
        }
        // Dentro do primeiro trecho (repete de 16 em 16) há por onde saltar, e nenhum salto é curto demais.
        assertTrue(g.arestas.take(64).any { it.isNotEmpty() })
        for (lista in g.arestas) for (e in lista) assertTrue(abs(e.para - (e.de + 1)) >= 16)
    }

    @Test
    fun omapaTemUmaVoltaEOFimDaMusicaNaoToca() {
        val a = analiseDeCurva(::doisTrechos, 124)
        val g = Grafo.montar(a)
        assertTrue("sem volta", g.ultima in 0 until 124)
        assertTrue(g.retorno in 0 until g.ultima)
        assertTrue(g.arestas[g.ultima].any { it.para == g.retorno })
        for (x in g.ultima + 1 until 124) assertTrue(g.arestas[x].isEmpty())
        for (lista in g.arestas) for (e in lista) assertTrue(e.para < g.ultima)
        // A volta sai da parte final e chega bem antes, para tocar de novo um pedaço grande da música.
        assertTrue("volta ${g.ultima} para ${g.retorno}", g.ultima > 124 * 0.66 && g.ultima - g.retorno >= 24)
    }

    @Test
    fun caminhoEsperaEntreSaltosEVoltaNaUltimaBatida() {
        val a = analiseDeCurva(::doisTrechos, 124)
        val g = Grafo.montar(a)
        val p = Pista(11025, ShortArray(124 * 5000 * 2), a.batidas, g, 120f, Array(124) { floatArrayOf(0f, 0f, 0f) })
        val c = Caminho(p, semente = 9)
        c.minimoBatidas = 8
        val tr = c.trechos(5000L * 4000)
        var desde = 0
        var saltos = 0
        for (i in 1 until tr.size) {
            assertTrue("passou da volta: ${tr[i].batida}", tr[i].batida <= g.ultima)
            if (tr[i].salto) {
                saltos++
                // Ou espera o mínimo de batidas, ou é a volta forçada na última batida.
                assertTrue("salto cedo demais ($desde batidas) de ${tr[i - 1].batida}", desde >= 8 || tr[i - 1].batida == g.ultima)
                desde = 0
            } else desde++
        }
        assertTrue("saltos $saltos", saltos > 20)
    }

    @Test
    fun achaAsBatidasEOAndamento() {
        val a = Analise.de(musica(), taxa)!!
        assertTrue("bpm ${a.bpm}", a.bpm in 114f..126f)
        assertTrue("batidas ${a.quantas}", a.quantas in 100..122)
        // As batidas ficam a cerca de meio segundo uma da outra.
        val espacos = (0 until a.quantas).map { a.batidas[it + 1] - a.batidas[it] }.sorted()
        assertTrue("mediana ${espacos[espacos.size / 2]}", espacos[espacos.size / 2] in 5200..5800)
    }

    @Test
    fun saltosFicamNaMesmaPosicaoDoCompasso() {
        val a = Analise.de(musica(), taxa)!!
        val g = Grafo.montar(a)
        assertEquals(4, g.compasso)
        assertTrue("sem saltos", g.total > 0)
        for (lista in g.arestas) for (e in lista) {
            assertTrue((e.para - (e.de + 1)) % 4 == 0)
            assertTrue(e.para in 1 until a.quantas)
            assertTrue(Math.abs(e.para - (e.de + 1)) >= 16)
        }
    }

    @Test
    fun caminhoTocaBatidasEmSequenciaESalta() {
        val mono = musica()
        val a = Analise.de(mono, taxa)!!
        val g = Grafo.montar(a)
        val p = pista(a, g, mono)
        val c = Caminho(p, semente = 3)
        // Sem salto nenhum, a primeira batida sai igual ao áudio original.
        val saida = ShortArray(2000)
        c.renderizar(0, 1000, saida)
        for (i in 0 until 1000) assertEquals(p.amostra(p.batidas[0] + i, 0), saida[2 * i])
        // Percorre 3 minutos virtuais: tem de saltar, e nunca passa do fim da música.
        val visitas = IntArray(p.quantas)
        val minutos3 = taxa * 180L
        c.renderizar(minutos3 - 1000, 1000, saida)
        val saltos = c.contar(minutos3, visitas)
        assertTrue("saltos $saltos", saltos > 5)
        assertTrue(visitas.sum() > 300)
    }

    @Test
    fun saltoPedidoVaiParaADestinoDepoisDaBatidaAtual() {
        val mono = musica()
        val a = Analise.de(mono, taxa)!!
        val p = pista(a, Grafo.montar(a), mono)
        val c = Caminho(p, semente = 1)
        val agora = taxa * 5L
        val (atual, _) = c.batidaEm(agora)
        c.saltarPara(agora, 20)
        val tam = p.tamanho(atual)
        // Logo depois do fim da batida atual, toca a 20.
        var f = agora
        while (c.batidaEm(f).first == atual) f += 50
        assertEquals(20, c.batidaEm(f).first)
        assertTrue(f - agora <= tam)
    }

    @Test
    fun cabecalhoWavTemOsCamposCertos() {
        val h = cabecalhoWav(48000, 1_000_000)
        assertEquals(44, h.size)
        assertEquals("RIFF", String(h, 0, 4))
        assertEquals("WAVE", String(h, 8, 4))
        val b = java.nio.ByteBuffer.wrap(h).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        assertEquals(2.toShort(), b.getShort(22))
        assertEquals(48000, b.getInt(24))
        assertEquals(192000, b.getInt(28))
        assertEquals(1_000_000, b.getInt(40))
    }
}
