package com.isaacconst.kiri.jukebox

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/** Um salto possível: ao fim da batida [de], seguir para o começo da batida [para]. [custo] menor = soa mais igual. */
class Aresta(val de: Int, val para: Int, val custo: Float)

/**
 * O mapa de saltos de uma música. Do fim da batida A só se pode pular para o começo de B quando
 * A parece com a batida que vem antes de B e a batida seguinte a A parece com B (o ouvido não
 * nota a emenda), e B fica na mesma posição do compasso que a batida seguinte a A teria.
 */
class Grafo(val compasso: Int, val arestas: Array<List<Aresta>>) {
    val total = arestas.sumOf { it.size }
    val comSaltos = arestas.count { it.isNotEmpty() }

    companion object {
        private const val POR_BATIDA = 4
        private const val CANDIDATAS = 8

        private fun dist(a: Analise, i: Int, j: Int): Float {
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

        fun montar(a: Analise): Grafo {
            val n = a.quantas
            val m = compasso(a)
            if (n < 4 * m) return Grafo(m, Array(n) { emptyList() })
            val minimo = 2 * m
            val custoDe = Array(n) { FloatArray(CANDIDATAS) { Float.MAX_VALUE } }
            val paraDe = Array(n) { IntArray(CANDIDATAS) { -1 } }
            for (x in 0 until n - 1) {
                for (y in 1 until n) {
                    val d = y - (x + 1)
                    if (d == 0 || abs(d) < minimo || d % m != 0) continue
                    val c = dist(a, x, y - 1) + dist(a, x + 1, y)
                    val cs = custoDe[x]
                    if (c >= cs[CANDIDATAS - 1]) continue
                    var p = CANDIDATAS - 1
                    while (p > 0 && cs[p - 1] > c) { cs[p] = cs[p - 1]; paraDe[x][p] = paraDe[x][p - 1]; p-- }
                    cs[p] = c; paraDe[x][p] = y
                }
            }
            val melhores = (0 until n).map { custoDe[it][0] }.filter { it < Float.MAX_VALUE }.sorted()
            if (melhores.isEmpty()) return Grafo(m, Array(n) { emptyList() })
            val mediana = melhores[melhores.size / 2]
            // O limite começa perto da mediana dos melhores casamentos e sobe até metade das batidas ter por onde saltar.
            var limite = mediana * 1.5f
            repeat(4) {
                if ((0 until n).count { custoDe[it][0] <= limite } >= n * 0.5f) return@repeat
                limite *= 1.3f
            }
            val arestas = Array(n) { x ->
                (0 until min(POR_BATIDA, CANDIDATAS)).filter { custoDe[x][it] <= limite && paraDe[x][it] >= 0 }
                    .map { Aresta(x, paraDe[x][it], custoDe[x][it]) }
            }
            return Grafo(m, arestas)
        }
    }
}
