package com.isaacconst.kiri.jukebox

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Mede se os saltos do Jukebox soam como a música tocando normalmente, em músicas de verdade. Só roda quando a pasta
 * de teste existe (KIRI_JB_DIR, com arquivos .raw de PCM 16 bits estéreo a 44,1 kHz); sem ela, não faz nada.
 * Os números vêm do áudio que o Caminho gera, com outras janelas e bandas das que a análise usa, para não medir a
 * análise com a própria régua. Cada medida do salto vem ao lado da mesma medida nas emendas naturais (batida seguinte
 * à batida), que é o que um ouvinte aceita como "sem emenda".
 */
class AvaliacaoJukeboxTest {
    private val pasta = File(System.getenv("KIRI_JB_DIR") ?: "/tmp/kiri-jb/dados")
    private val destino = File(System.getenv("KIRI_JB_OUT") ?: "/tmp/kiri-jb/resultado.txt")
    private val segundos = (System.getenv("KIRI_JB_SEG") ?: "300").toInt()
    private val sementes = longArrayOf(11, 22, 33)
    private val taxaM = 22050

    private fun ler(f: File): AudioDecodificado {
        val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        val pcm = ShortArray(b.remaining() / 2)
        b.asShortBuffer().get(pcm)
        return AudioDecodificado(44100, pcm, pcm.size / 2)
    }

    private class Espectro(val mel: Array<FloatArray>, val chroma: Array<FloatArray>)

    private val bandas = 64
    private val janela = 1024
    private val salto = 256
    private val fft = Fft(janela)
    private val hann = FloatArray(janela) { (0.5 - 0.5 * cos(2 * PI * it / (janela - 1))).toFloat() }
    private val filtros: Array<Pair<Int, FloatArray>> = run {
        fun mel(f: Double) = 2595 * log10(1 + f / 700)
        fun hz(m: Double) = 700 * (10.0.pow(m / 2595) - 1)
        val pontos = DoubleArray(bandas + 2) { hz(mel(40.0) + (mel(9000.0) - mel(40.0)) * it / (bandas + 1)) }
        val larg = taxaM.toDouble() / janela
        Array(bandas) { b ->
            val a = pontos[b]; val c = pontos[b + 1]; val d = pontos[b + 2]
            val ini = (a / larg).toInt(); val fim = min((d / larg).toInt() + 1, janela / 2)
            val w = FloatArray(max(1, fim - ini)) { q ->
                val f = (ini + q) * larg
                max(0.0, if (f < c) (f - a) / (c - a) else (d - f) / (d - c)).toFloat()
            }
            val s = w.sum(); if (s > 0) for (i in w.indices) w[i] /= s
            ini to w
        }
    }
    private val fftC = Fft(4096)
    private val hannC = FloatArray(4096) { (0.5 - 0.5 * cos(2 * PI * it / 4095)).toFloat() }
    private val classeC = IntArray(2048) { k ->
        val f = k * taxaM / 4096.0
        if (f < 90 || f > 2500) -1 else (((12 * kotlin.math.log2(f / 261.6256)).let { Math.round(it).toInt() } % 12) + 12) % 12
    }

    /** Mono a 22,05 kHz do áudio estéreo a 44,1 kHz. */
    private fun mono22(pcm: ShortArray, quadros: Int): FloatArray = FloatArray(quadros / 2) { j ->
        (pcm[4 * j] + pcm[4 * j + 1] + pcm[4 * j + 2] + pcm[4 * j + 3]) / (4f * 32768f)
    }

    private fun espectro(x: FloatArray): Espectro {
        val nf = (x.size - janela) / salto + 1
        val re = FloatArray(janela); val im = FloatArray(janela)
        val mel = Array(nf) { FloatArray(bandas) }
        for (t in 0 until nf) {
            val o = t * salto
            for (k in 0 until janela) { re[k] = x[o + k] * hann[k]; im[k] = 0f }
            fft.transformar(re, im)
            for (b in 0 until bandas) {
                val (ini, w) = filtros[b]
                var e = 0f
                for (q in w.indices) { val k = ini + q; e += (re[k] * re[k] + im[k] * im[k]) * w[q] }
                mel[t][b] = 10f * log10(max(e, 1e-9f))
            }
        }
        val passoC = 1024
        val nc = (x.size - 4096) / passoC + 1
        val re2 = FloatArray(4096); val im2 = FloatArray(4096)
        val chroma = Array(max(nc, 0)) { FloatArray(12) }
        for (t in 0 until nc) {
            val o = t * passoC
            for (k in 0 until 4096) { re2[k] = x[o + k] * hannC[k]; im2[k] = 0f }
            fftC.transformar(re2, im2)
            for (k in 1 until 2048) { val c = classeC[k]; if (c >= 0) chroma[t][c] += sqrt(sqrt(re2[k] * re2[k] + im2[k] * im2[k])) }
            var n = 0f; for (c in 0 until 12) n += chroma[t][c] * chroma[t][c]
            n = sqrt(n); if (n > 1e-6f) for (c in 0 until 12) chroma[t][c] /= n
        }
        return Espectro(mel, chroma)
    }

    private fun media(m: Array<FloatArray>, de: Int, ate: Int): FloatArray? {
        val a = de.coerceAtLeast(0); val b = ate.coerceAtMost(m.size)
        if (b - a < 1) return null
        val r = FloatArray(m[0].size)
        for (t in a until b) for (k in r.indices) r[k] += m[t][k]
        for (k in r.indices) r[k] /= (b - a)
        return r
    }

    private fun dist(a: FloatArray, b: FloatArray): Float { var s = 0f; for (k in a.indices) { val d = a[k] - b[k]; s += d * d }; return sqrt(s / a.size) }
    private fun cos(a: FloatArray, b: FloatArray): Float {
        var s = 0f; var na = 0f; var nb = 0f
        for (k in a.indices) { s += a[k] * b[k]; na += a[k] * a[k]; nb += b[k] * b[k] }
        return if (na < 1e-9f || nb < 1e-9f) 0f else s / sqrt(na * nb)
    }

    private class Medidas(
        val degrau: Float,      // diferença de timbre entre 100 ms antes e 100 ms depois da emenda
        val timbre3s: Float,    // diferença de timbre entre 3 s antes e 3 s depois
        val notas3s: Float,     // semelhança das notas entre 3 s antes e 3 s depois (1 = iguais)
        val queda: Float,       // energia mais baixa na emenda, em relação ao entorno (1 = sem queda)
        val dupla: Boolean,     // dois ataques fortes quase juntos na emenda
    )

    private fun medir(esp: Espectro, st: FloatArray, pcm: ShortArray, quadro44: Long): Medidas? {
        val t = (quadro44 / 2).toInt()           // amostra a 22,05 kHz
        val f = t / salto                         // quadro de mel
        val fc = t / 1024
        val dez = (0.1 * taxaM / salto).toInt()
        val a = media(esp.mel, f - dez, f) ?: return null
        val d = media(esp.mel, f, f + dez) ?: return null
        val tres = (3.0 * taxaM / salto).toInt()
        val a3 = media(esp.mel, f - tres, f) ?: return null
        val d3 = media(esp.mel, f, f + tres) ?: return null
        val tc = (3.0 * taxaM / 1024).toInt()
        val c1 = media(esp.chroma, fc - tc, fc) ?: return null
        val c2 = media(esp.chroma, fc, fc + tc) ?: return null
        // Queda de energia: janelas de 4 ms de RMS no áudio de 44,1 kHz.
        fun rms(i: Int): Float { // i em quadros de 44,1k, janela de 176
            var s = 0.0; var n = 0
            for (k in i until i + 176) { val ix = k * 2; if (ix + 1 >= pcm.size || ix < 0) continue; val v = (pcm[ix] + pcm[ix + 1]) / 65536.0; s += v * v; n++ }
            return if (n == 0) 0f else sqrt(s / n).toFloat()
        }
        val q = quadro44.toInt()
        val antes = (0 until 6).map { rms(q - 3528 + 176 * it - 352) }.average()      // 80 a 30 ms antes
        val depois = (0 until 6).map { rms(q + 1764 + 176 * it) }.average()          // 40 a 90 ms depois
        var minimo = Float.MAX_VALUE
        var i = q - 441
        while (i <= q + 1323) { minimo = min(minimo, rms(i)); i += 88 }
        val ref = (antes + depois) / 2
        val queda = if (ref < 1e-4) 1f else (minimo / ref).toFloat().coerceAtMost(1.5f)
        // Dois ataques: picos do fluxo espectral dentro de 50 ms da emenda.
        val janelaF = (0.25 * taxaM / salto).toInt()
        val mx = (max(1, f - janelaF)..min(esp.mel.size - 1, f + janelaF)).maxOfOrNull { fluxo(esp, it) } ?: 0f
        val pico = (f - 4..f + 4).filter { it in 1 until esp.mel.size - 1 }.filter {
            val x = fluxo(esp, it); x > 0.45f * mx && x >= fluxo(esp, it - 1) && x > fluxo(esp, it + 1)
        }
        val dupla = pico.size >= 2 && pico.last() - pico.first() >= 2
        return Medidas(dist(a, d), dist(a3, d3), cos(c1, c2), queda, dupla)
    }

    private fun fluxo(e: Espectro, t: Int): Float { var s = 0f; for (b in 0 until bandas) s += max(0f, e.mel[t][b] - e.mel[t - 1][b]); return s }

    /** Distância média, quadro a quadro, entre [n] quadros do espectro a partir de [a] e de [b]. */
    private fun distSeq(m: Array<FloatArray>, a: Int, b: Int, n: Int): Float? {
        if (a < 0 || b < 0 || a + n > m.size || b + n > m.size) return null
        var s = 0f
        for (k in 0 until n) s += dist(m[a + k], m[b + k])
        return s / n
    }

    private val fft5 = Fft(512)
    private val hann5 = FloatArray(512) { (0.5 - 0.5 * cos(2 * PI * it / 511)).toFloat() }

    /** Força de ataque a cada 5,8 ms (janela de 23 ms, 16 faixas de 60 Hz a 8 kHz). */
    private fun ataqueFino(x: FloatArray): FloatArray {
        val nf = (x.size - 512) / 128 + 1
        val re = FloatArray(512); val im = FloatArray(512)
        val limites = IntArray(17) { (60.0 * (8000.0 / 60.0).pow(it / 16.0) / (taxaM / 512.0)).toInt().coerceIn(1, 255) }
        var anterior = FloatArray(16)
        val r = FloatArray(nf)
        for (t in 0 until nf) {
            val o = t * 128
            for (k in 0 until 512) { re[k] = x[o + k] * hann5[k]; im[k] = 0f }
            fft5.transformar(re, im)
            val atual = FloatArray(16)
            for (b in 0 until 16) {
                var e = 0f
                for (k in limites[b] until max(limites[b] + 1, limites[b + 1])) e += re[k] * re[k] + im[k] * im[k]
                atual[b] = 10f * log10(max(e, 1e-9f))
            }
            if (t > 0) { var f = 0f; for (b in 0 until 16) f += max(0f, atual[b] - anterior[b]); r[t] = f }
            anterior = atual
        }
        return r
    }

    /** Onde, em ms em relação a [quadro22] (amostras a 22,05 kHz), fica o ataque mais forte num raio de 60 ms; nulo se não há ataque claro. */
    private fun deslocamentoDoAtaque(a: FloatArray, quadro22: Int): Float? {
        val c = quadro22 / 128
        val raio = (0.06 * taxaM / 128).toInt()
        if (c - raio < 1 || c + raio >= a.size) return null
        var melhor = c; var soma = 0f
        for (i in c - raio..c + raio) { soma += a[i]; if (a[i] > a[melhor]) melhor = i }
        val media = soma / (2 * raio + 1)
        if (a[melhor] < 2.5f * media) return null
        return (melhor * 128 - quadro22) * 1000f / taxaM
    }

    private fun mediana(l: List<Float>) = if (l.isEmpty()) Float.NaN else l.sorted()[l.size / 2]
    private fun pct(l: List<Float>, p: Double) = if (l.isEmpty()) Float.NaN else l.sorted()[((l.size - 1) * p).toInt()]
    private fun f1(x: Float) = if (x.isNaN()) "  - " else "%.2f".format(x)

    @Test
    fun avaliar() {
        System.getenv("KIRI_JB_CTX")?.let { AjusteGrafo.contexto = it.toInt() }
        System.getenv("KIRI_JB_LIM")?.let { AjusteGrafo.limiar = it.toFloat() }
        System.getenv("KIRI_JB_MIN")?.let { AjusteGrafo.minimoSalto = it.toInt() }
        val minBat = System.getenv("KIRI_JB_MINBAT")?.toInt()
        val arquivos = pasta.listFiles { f -> f.extension == "raw" }?.sortedBy { it.name }.orEmpty()
        assumeTrue("sem músicas de teste em $pasta", arquivos.isNotEmpty())
        val linhas = ArrayList<String>()
        linhas += "ajuste: contexto=${AjusteGrafo.contexto} limiar=${AjusteGrafo.limiar} minSalto=${AjusteGrafo.minimoSalto} minBatidas=${minBat ?: 8}"
        linhas += "música      bpm  batidas saltosPoss  saltos/${segundos}s  gap(s)  span(med)  curtos%  cobertura%  | degrau pulo/nat  timbre3s pulo/nat  notas3s pulo/nat  queda<.6% pulo/nat  dupla% pulo/nat"
        val tot = ArrayList<DoubleArray>()
        for (arq in arquivos) {
            val audio = ler(arq)
            val t0 = System.nanoTime()
            val pista = try { pistaDe(audio) } catch (e: Exception) { linhas += "%-10s  falhou: %s".format(arq.nameWithoutExtension.take(10), e.message); continue }
            val ms = (System.nanoTime() - t0) / 1_000_000
            val total = taxaM.toLong() * 2 * segundos
            val quadros = pista.taxa.toLong() * segundos
            val orig = espectro(mono22(pista.pcm, pista.pcm.size / 2).let { it })
            val aleat = java.util.Random(5)
            val dAleat = (0 until 3000).mapNotNull {
                val a = aleat.nextInt(orig.mel.size); val b = aleat.nextInt(orig.mel.size)
                if (abs(a - b) < 800) null else distSeq(orig.mel, a, b, 1)
            }.average().toFloat()
            val seq = (2.0 * taxaM / salto).toInt()
            val ctxAntes = ArrayList<Float>(); val ctxDepois = ArrayList<Float>()
            val monoOrig = mono22(pista.pcm, pista.pcm.size / 2)
            val ataqueOrig = ataqueFino(monoOrig)
            val gradeDeslizada = ArrayList<Float>()
            val pulos = ArrayList<Medidas>(); val nat = ArrayList<Medidas>()
            var nSaltos = 0; var spans = ArrayList<Float>(); var curtos = 0; var cobertura = 0.0; var gaps = ArrayList<Float>()
            for (semente in sementes) {
                val c = Caminho(pista, semente)
                if (minBat != null) c.minimoBatidas = minBat
                val saida = ShortArray((quadros * 2).toInt())
                c.renderizar(0, quadros.toInt(), saida)
                val esp = espectro(mono22(saida, quadros.toInt()))
                val st = FloatArray(0)
                val tr = c.trechos(quadros)
                val vistas = HashSet<Int>()
                var ultimoSalto = 0L
                for (i in 1 until tr.size) {
                    val s = tr[i]; val ant = tr[i - 1]
                    vistas += s.batida
                    if (s.inicio < taxaM || s.inicio > quadros - taxaM * 4) continue
                    val m = medir(esp, st, saida, s.inicio) ?: continue
                    if (s.salto) {
                        pulos += m; nSaltos++
                        val fa = pista.batidas[ant.batida + 1] / 2 / salto; val fb = pista.batidas[s.batida] / 2 / salto
                        val oa = deslocamentoDoAtaque(ataqueOrig, pista.batidas[ant.batida + 1] / 2); val ob = deslocamentoDoAtaque(ataqueOrig, pista.batidas[s.batida] / 2)
                        if (oa != null && ob != null) gradeDeslizada += abs(ob - oa)
                        distSeq(orig.mel, fa - seq, fb - seq, seq)?.let { ctxAntes += 1f - it / dAleat }
                        distSeq(orig.mel, fa, fb, seq)?.let { ctxDepois += 1f - it / dAleat }
                        val sp = abs(s.batida - (ant.batida + 1))
                        spans += sp.toFloat(); if (sp < 16) curtos++
                        gaps += (s.inicio - ultimoSalto).toFloat() / pista.taxa; ultimoSalto = s.inicio
                    } else if (i % 3 == 0) nat += m
                }
                cobertura += vistas.size.toDouble() / pista.quantas
            }
            fun par(sel: (Medidas) -> Float) = f1(mediana(pulos.map(sel))) + "/" + f1(mediana(nat.map(sel)))
            val dipP = 100.0 * pulos.count { it.queda < 0.6f } / max(1, pulos.size); val dipN = 100.0 * nat.count { it.queda < 0.6f } / max(1, nat.size)
            val dupP = 100.0 * pulos.count { it.dupla } / max(1, pulos.size); val dupN = 100.0 * nat.count { it.dupla } / max(1, nat.size)
            val p90 = "%s/%s".format(f1(pct(pulos.map { it.degrau }, 0.9)), f1(pct(nat.map { it.degrau }, 0.9)))
            val p10q = "%s/%s".format(f1(pct(pulos.map { it.queda }, 0.1)), f1(pct(nat.map { it.queda }, 0.1)))
            linhas += "%-10s %5.1f %7d %10d %11.1f %7.1f %9.0f %8.0f %11.0f  | %s   %s   %s   %.0f/%.0f   %.0f/%.0f   | %s/%s %s/%s %.0f  p90degrau %s p10queda %s grade(mediana/p90 ms, >25ms%%) %.1f/%.1f/%.0f (analise %d ms)".format(
                arq.nameWithoutExtension.take(10), pista.bpm, pista.quantas, pista.grafo.total, nSaltos / sementes.size.toDouble(),
                mediana(gaps), mediana(spans), 100.0 * curtos / max(1, nSaltos), 100.0 * cobertura / sementes.size,
                par { it.degrau }, par { it.timbre3s }, par { it.notas3s }, dipP, dipN, dupP, dupN,
                f1(mediana(ctxAntes)), f1(pct(ctxAntes, 0.1)), f1(mediana(ctxDepois)), f1(pct(ctxDepois, 0.1)),
                100.0 * ctxAntes.indices.count { ctxAntes[it] < 0.3f || ctxDepois.getOrElse(it) { 1f } < 0.3f } / max(1, ctxAntes.size), p90, p10q, mediana(gradeDeslizada), pct(gradeDeslizada, 0.9), 100.0 * gradeDeslizada.count { it > 25f } / max(1, gradeDeslizada.size), ms,
            )
            tot += doubleArrayOf(
                mediana(pulos.map { it.degrau }).toDouble() / mediana(nat.map { it.degrau }),
                mediana(pulos.map { it.timbre3s }).toDouble() / mediana(nat.map { it.timbre3s }),
                mediana(pulos.map { it.notas3s }).toDouble() / mediana(nat.map { it.notas3s }),
                dipP, dipN, dupP, dupN, 100.0 * curtos / max(1, nSaltos), nSaltos / sementes.size.toDouble(), 100.0 * cobertura / sementes.size,
                mediana(ctxAntes).toDouble(), mediana(ctxDepois).toDouble(), pct(ctxAntes, 0.1).toDouble(), pct(ctxDepois, 0.1).toDouble(),
                mediana(gradeDeslizada).toDouble(), 100.0 * gradeDeslizada.count { it > 25f } / max(1, gradeDeslizada.size),
            )
        }
        if (tot.isNotEmpty()) {
            fun m(i: Int) = tot.map { it[i] }.average()
            linhas += "MÉDIA: degrau pulo/nat %.2f | timbre3s pulo/nat %.2f | notas3s pulo/nat %.2f | queda%% %.0f/%.0f | dupla%% %.0f/%.0f | curtos %.0f%% | saltos %.0f | cobertura %.0f%% | contexto2s antes %.2f (p10 %.2f) depois %.2f (p10 %.2f) | grade desalinhada mediana %.1f ms, >25ms %.0f%%".format(m(0), m(1), m(2), m(3), m(4), m(5), m(6), m(7), m(8), m(9), m(10), m(12), m(11), m(13), m(14), m(15))
        }
        destino.writeText(linhas.joinToString("\n") + "\n")
        println(linhas.joinToString("\n"))
    }
}
