package com.isaacconst.kiri.jukebox

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Um salto possível: ao fim da batida [de], seguir para o começo da batida [para]. [custo] menor = soa mais igual. */
class Aresta(val de: Int, val para: Int, val custo: Float)

/** Valores que decidem quais saltos entram no mapa. Ficam à mostra para os testes de qualidade os variarem. */
internal object AjusteGrafo {
    /** Quantas batidas de cada lado da emenda têm de combinar. */
    @Volatile var contexto = 16
    /** O custo de um salto não passa disto vezes a distância típica entre duas batidas vizinhas. */
    @Volatile var limiar = 0.8f
    /** Menor distância de um salto, em batidas: abaixo disso a música parece travar num laço. */
    @Volatile var minimoSalto = 16
}

/**
 * O mapa de saltos de uma música. Do fim da batida A só se pode pular para o começo de B quando as batidas que
 * vinham antes de A parecem com as que vinham antes de B, as que vêm depois de A parecem com as que vêm depois de B
 * (a música continua fazendo sentido dos dois lados da emenda) e B fica na mesma posição do compasso que a batida
 * seguinte a A teria. Só entram os saltos tão parecidos quanto duas batidas vizinhas são entre si.
 */
class Grafo(
    val compasso: Int,
    val arestas: Array<List<Aresta>>,
    /** Os melhores destinos de cada batida, mesmo os que não passam do limite: servem ao pedido de "saltar agora". */
    val melhores: Array<List<Aresta>> = arestas,
    /** A última batida que toca: ao chegar nela o Jukebox volta para [retorno] (o fim da música não toca). -1 sem saltos. */
    val ultima: Int = -1,
    val retorno: Int = -1,
) {
    val total = arestas.sumOf { it.size }
    val comSaltos = arestas.count { it.isNotEmpty() }

    companion object {
        private const val POR_BATIDA = 4
        private const val CANDIDATAS = 8

        /** A que ponto duas batidas diferem: timbre, notas e volume, tudo na mesma escala. */
        internal fun dist(a: Analise, i: Int, j: Int): Float {
            var t = 0f
            var c = 0f
            for (k in 0 until 12) {
                val dt = a.timbre[i][k] - a.timbre[j][k]; t += dt * dt
                val dc = a.notas[i][k] - a.notas[j][k]; c += dc * dc
            }
            val v = a.volume[i] - a.volume[j]
            return sqrt(t / 12f + 2f * c + 0.5f * v * v)
        }

        /** 3 batidas por compasso se a música se repete melhor de 3 em 3; senão 4 (a grande maioria). */
        internal fun compasso(a: Analise): Int {
            val n = a.quantas
            fun media(l: Int): Float { var s = 0f; val q = n - l; for (i in 0 until q) s += dist(a, i, i + l); return if (q > 0) s / q else Float.MAX_VALUE }
            return if (n > 24 && media(3) < 0.85f * media(4)) 3 else 4
        }

        private fun vazio(m: Int, n: Int) = Grafo(m, Array(n) { emptyList() })

        fun montar(a: Analise): Grafo {
            val n = a.quantas
            val m = compasso(a)
            if (n < 4 * m) return vazio(m, n)
            val k = min(AjusteGrafo.contexto, n / 8).coerceAtLeast(2)
            val minTermos = min(4, k)
            val minimo = max(2 * m, min(AjusteGrafo.minimoSalto, n / 4)).let { ((it + m - 1) / m) * m }

            // Distância entre todo par de batidas (a matriz é simétrica; guarda inteira para ler rápido).
            val d = FloatArray(n * n)
            for (i in 0 until n) for (j in i + 1 until n) { val v = dist(a, i, j); d[i * n + j] = v; d[j * n + i] = v }
            val peso = FloatArray(k) { 1f / (1f + 0.35f * it) }

            // Custo de saltar do fim de x para o começo de y: as batidas ao redor, dos dois lados, comparadas em fila.
            fun custo(x: Int, y: Int): Float {
                var s = 0f; var w = 0f
                var antes = 0
                for (q in 0 until k) { val i = x - q; val j = y - 1 - q; if (i < 0 || j < 0) break; s += peso[q] * d[i * n + j]; w += peso[q]; antes++ }
                var depois = 0
                for (q in 0 until k) { val i = x + 1 + q; val j = y + q; if (i >= n || j >= n) break; s += peso[q] * d[i * n + j]; w += peso[q]; depois++ }
                return if (antes < minTermos || depois < minTermos) Float.MAX_VALUE else s / w
            }

            val custoDe = Array(n) { FloatArray(CANDIDATAS) { Float.MAX_VALUE } }
            val paraDe = Array(n) { IntArray(CANDIDATAS) { -1 } }
            for (x in 0 until n - 1) {
                for (y in 1 until n) {
                    val salto = y - (x + 1)
                    if (abs(salto) < minimo || salto % m != 0) continue
                    val c = custo(x, y)
                    val cs = custoDe[x]
                    if (c >= cs[CANDIDATAS - 1]) continue
                    var p = CANDIDATAS - 1
                    while (p > 0 && cs[p - 1] > c) { cs[p] = cs[p - 1]; paraDe[x][p] = paraDe[x][p - 1]; p-- }
                    cs[p] = c; paraDe[x][p] = y
                }
            }
            val vizinhas = (0 until n - 1).map { d[it * n + it + 1] }.sorted()
            val limite = vizinhas[vizinhas.size / 2] * AjusteGrafo.limiar

            fun lista(x: Int, ate: Float) = (0 until min(POR_BATIDA, CANDIDATAS)).filter { custoDe[x][it] <= ate && paraDe[x][it] >= 0 }
                .map { Aresta(x, paraDe[x][it], custoDe[x][it]) }
            val melhores = Array(n) { x -> (0 until min(POR_BATIDA, CANDIDATAS)).filter { paraDe[x][it] >= 0 }.map { Aresta(x, paraDe[x][it], custoDe[x][it]) } }
            val arestas = Array(n) { lista(it, limite) }

            // A volta: a última batida a tocar, de onde se salta de volta para a primeira metade da música.
            val volta = escolherVolta(n, limite, melhores) ?: return Grafo(m, Array(n) { emptyList() }, melhores)
            val ultima = volta.de
            val limpas = Array(n) { x -> if (x > ultima) emptyList() else arestas[x].filter { it.para < ultima } }
            if (limpas[ultima].none { it.para == volta.para }) limpas[ultima] = limpas[ultima] + volta
            return Grafo(m, limpas, melhores, ultima, volta.para)
        }

        /**
         * O salto que fecha o laço: sai o mais tarde possível (para tocar quase toda a música), mas só de onde chega
         * antes do meio da música. Aceita cada vez mais custo se não achar, e por último o que houver.
         */
        private fun escolherVolta(n: Int, limite: Float, melhores: Array<List<Aresta>>): Aresta? {
            val todas = melhores.toList().flatten().filter { it.para < it.de }
            for ((fonteMin, destinoMax, folga) in listOf(Triple(0.66, 0.5, 1f), Triple(0.66, 0.66, 1.4f), Triple(0.5, 0.66, 2f), Triple(0.4, 0.8, 100f))) {
                val c = todas.filter { it.de >= n * fonteMin && it.para <= n * destinoMax && it.custo <= limite * folga }
                if (c.isNotEmpty()) return c.maxByOrNull { it.de - it.custo / limite * n * 0.02f }
            }
            return null
        }
    }
}
