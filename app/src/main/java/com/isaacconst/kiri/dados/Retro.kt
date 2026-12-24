package com.isaacconst.kiri.dados

import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import android.util.Base64
import com.isaacconst.kiri.letras.Lrc
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.sqrt

/**
 * O cartão da retrospectiva no Início só aparece nos últimos 10 dias de cada mês e em todo o mês de
 * dezembro. A tela continua aberta o ano todo, em Configurações e nas Estatísticas.
 */
fun naJanelaDaRetro(hoje: Calendar = Calendar.getInstance()): Boolean {
    if (hoje.get(Calendar.MONTH) == Calendar.DECEMBER) return true
    return hoje.get(Calendar.DAY_OF_MONTH) > hoje.getActualMaximum(Calendar.DAY_OF_MONTH) - 10
}

data class MusicaRetro(val titulo: String, val artista: String, val videoId: String?, val capaUrl: String?, val vezes: Int) {
    fun paraMusica() = Musica(id = videoId ?: "$titulo|$artista", titulo = titulo, artista = artista, capa = 0, duracaoMs = 0, videoId = videoId, capaUrl = capaUrl)
}

data class ArtistaRetro(val nome: String, val vezes: Int, val capaUrl: String?)

/** Resumo de um período de escuta, o mesmo que vai no código para comparar com amigos. */
data class Retro(
    val nome: String,
    val periodo: String,
    val minutos: Long,
    val audicoes: Int,
    val musicasDistintas: Int,
    val artistasDistintos: Int,
    val topMusicas: List<MusicaRetro>,
    val topArtistas: List<ArtistaRetro>,
    val horaPico: Int,
    val diaPico: Int,
    /** Minutos por mês (ano), por dia (mês) ou por ano (tudo), para o gráfico. */
    val serie: List<Pair<String, Long>> = emptyList(),
    val novosArtistas: Int = 0,
    val artistaNovo: ArtistaRetro? = null,
    val minutosAnterior: Long? = null,
    val rotuloAnterior: String? = null,
) {
    /** Um rótulo divertido a partir do jeito de ouvir. */
    val perfil: Pair<String, String>
        get() {
            val fatiaTop = topArtistas.firstOrNull()?.vezes?.toFloat()?.div(audicoes.coerceAtLeast(1)) ?: 0f
            val variedade = musicasDistintas.toFloat() / audicoes.coerceAtLeast(1)
            return when {
                fatiaTop >= .35f -> tr("Fiel ao favorito") to tr("{0} tocou em mais de um terço do tempo.", topArtistas.first().nome)
                variedade >= .75f -> tr("Sempre descobrindo") to tr("Quase toda música foi uma música nova.")
                variedade <= .3f -> tr("No repeat") to tr("Quando gosta, ouve de novo e de novo.")
                else -> tr("Equilíbrio") to tr("Um pouco de tudo: favoritas e novidades.")
            }
        }

    val turno: String
        get() = when (horaPico) {
            in 5..11 -> tr("de manhã")
            in 12..17 -> tr("à tarde")
            in 18..23 -> tr("à noite")
            else -> tr("de madrugada")
        }

    fun codigo(): String {
        val o = JSONObject()
            .put("v", 1).put("n", nome).put("p", periodo).put("m", minutos).put("a", audicoes)
            .put("md", musicasDistintas).put("ad", artistasDistintos).put("h", horaPico).put("d", diaPico)
            .put("tm", JSONArray().apply { topMusicas.take(15).forEach { put(JSONArray().put(it.titulo).put(it.artista).put(it.videoId ?: "").put(it.vezes)) } })
            .put("ta", JSONArray().apply { topArtistas.take(15).forEach { put(JSONArray().put(it.nome).put(it.vezes)) } })
        val bruto = o.toString().toByteArray()
        val d = Deflater(Deflater.BEST_COMPRESSION).apply { setInput(bruto); finish() }
        val saida = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!d.finished()) saida.write(buf, 0, d.deflate(buf))
        d.end()
        return PREFIXO + Base64.encodeToString(saida.toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    companion object {
        const val PREFIXO = "KIRI-RETRO:"

        /** Lê o código de um amigo dentro de qualquer texto colado ou compartilhado. */
        fun deCodigo(texto: String): Retro? = runCatching {
            val c = Regex("${PREFIXO}([A-Za-z0-9_-]+)").find(texto)?.groupValues?.get(1) ?: return null
            val bytes = Base64.decode(c, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val inf = Inflater().apply { setInput(bytes) }
            val saida = ByteArrayOutputStream()
            val buf = ByteArray(1024)
            var voltas = 0
            while (!inf.finished() && voltas++ < 512) { val n = inf.inflate(buf); if (n == 0 && inf.needsInput()) break; saida.write(buf, 0, n) }
            inf.end()
            val o = JSONObject(saida.toString(Charsets.UTF_8.name()))
            val tm = o.getJSONArray("tm"); val ta = o.getJSONArray("ta")
            Retro(
                o.optString("n", tr("Amigo")), o.optString("p"), o.optLong("m"), o.optInt("a"), o.optInt("md"), o.optInt("ad"),
                (0 until tm.length()).map { i ->
                    val a = tm.getJSONArray(i)
                    val id = a.optString(2).ifBlank { null }
                    MusicaRetro(a.getString(0), a.getString(1), id, id?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }, a.optInt(3))
                },
                (0 until ta.length()).map { i -> ta.getJSONArray(i).let { ArtistaRetro(it.getString(0), it.optInt(1), null) } },
                o.optInt("h"), o.optInt("d"),
            )
        }.getOrNull()

        enum class Serie { Meses, Dias, Anos }

        private val meses = listOf(txt("jan"), txt("fev"), txt("mar"), txt("abr"), txt("mai"), txt("jun"), txt("jul"), txt("ago"), txt("set"), txt("out"), txt("nov"), txt("dez"))

        fun calcular(
            historico: List<Armazem.Audicao>, desde: Long, nome: String, periodo: String,
            ate: Long = Long.MAX_VALUE, serie: Serie? = null, desdeAnterior: Long? = null, rotuloAnterior: String? = null,
        ): Retro? {
            val dados = historico.filter { it.em in desde until ate }
            if (dados.isEmpty()) return null
            val musicas = dados.groupBy { it.musica.videoId ?: it.musica.id }.map { (_, l) ->
                val m = l.first().musica
                MusicaRetro(m.titulo, m.artista, m.videoId, m.capaUrl, l.size)
            }.sortedByDescending { it.vezes }
            val artistas = dados.groupBy { Lrc.primeiroArtista(it.musica.artista) }.filterKeys { it.isNotBlank() }
                .map { (n, l) -> ArtistaRetro(n, l.size, l.first().musica.capaUrl) }.sortedByDescending { it.vezes }
            val c = Calendar.getInstance()
            val horas = IntArray(24); val dias = IntArray(8)
            dados.forEach { c.timeInMillis = it.em; horas[c.get(Calendar.HOUR_OF_DAY)]++; dias[c.get(Calendar.DAY_OF_WEEK)]++ }
            // Artistas que aparecem pela primeira vez no período (só faz sentido se havia histórico antes).
            val antes = historico.filter { it.em < desde }
            val conhecidos = antes.map { Lrc.primeiroArtista(it.musica.artista) }.toSet()
            val novos = if (antes.isEmpty()) emptyList() else artistas.filter { it.nome !in conhecidos }
            val pontos: List<Pair<String, Long>> = when (serie) {
                Serie.Meses -> {
                    val m = LongArray(12)
                    dados.forEach { c.timeInMillis = it.em; m[c.get(Calendar.MONTH)] += it.ouvidoMs }
                    m.indices.map { tr(meses[it]) to m[it] / 60_000 }
                }
                Serie.Dias -> {
                    c.timeInMillis = desde
                    val n = c.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val d = LongArray(n)
                    dados.forEach { c.timeInMillis = it.em; d[c.get(Calendar.DAY_OF_MONTH) - 1] += it.ouvidoMs }
                    d.indices.map { (it + 1).toString() to d[it] / 60_000 }
                }
                Serie.Anos -> dados.groupBy { c.timeInMillis = it.em; c.get(Calendar.YEAR) }.toSortedMap()
                    .map { (a, l) -> a.toString() to l.sumOf { it.ouvidoMs } / 60_000 }
                null -> emptyList()
            }
            val anterior = desdeAnterior?.let { d -> historico.filter { it.em in d until desde }.sumOf { it.ouvidoMs } / 60_000 }
            return Retro(
                nome, periodo, dados.sumOf { it.ouvidoMs } / 60_000, dados.size, musicas.size, artistas.size,
                musicas.take(15), artistas.take(15),
                horas.indices.maxBy { horas[it] }, dias.indices.maxBy { dias[it] },
                pontos, novos.size, novos.firstOrNull(), anterior?.takeIf { it > 0 }, rotuloAnterior,
            )
        }
    }
}

/** Quanto duas retrospectivas combinam e o que têm em comum. */
data class Comparacao(val pontos: Int, val artistas: List<String>, val musicas: List<MusicaRetro>, val mix: List<Musica>)

fun comparar(eu: Retro, amigo: Retro): Comparacao {
    fun fatias(l: List<Pair<String, Int>>): Map<String, Float> {
        val total = l.sumOf { it.second }.coerceAtLeast(1).toFloat()
        return l.associate { it.first.lowercase().trim() to it.second / total }
    }
    val a1 = fatias(eu.topArtistas.map { it.nome to it.vezes }); val a2 = fatias(amigo.topArtistas.map { it.nome to it.vezes })
    val chave = { m: MusicaRetro -> m.videoId ?: (m.titulo + "|" + m.artista) }
    val m1 = fatias(eu.topMusicas.map { chave(it) to it.vezes }); val m2 = fatias(amigo.topMusicas.map { chave(it) to it.vezes })
    val simA = a1.keys.intersect(a2.keys).sumOf { minOf(a1[it]!!, a2[it]!!).toDouble() }
    val simM = m1.keys.intersect(m2.keys).sumOf { minOf(m1[it]!!, m2[it]!!).toDouble() }
    val bruto = (.7 * simA + .3 * simM).coerceIn(0.0, 1.0)
    // A raiz deixa a nota mais justa: poucos artistas em comum já contam bastante.
    val pontos = (sqrt(bruto) * 100).toInt().coerceIn(if (simA > 0) 5 else 0, 100)
    val comuns = eu.topArtistas.filter { it.nome.lowercase().trim() in a2.keys }.map { it.nome }
    val chavesAmigo = amigo.topMusicas.map(chave).toSet()
    val musicasComuns = eu.topMusicas.filter { chave(it) in chavesAmigo }
    // Mix: alterna as favoritas de cada um, começando pelas que os dois gostam.
    val mix = buildList {
        addAll(musicasComuns)
        val restoEu = eu.topMusicas.filter { it !in musicasComuns }; val restoAmigo = amigo.topMusicas.filter { chave(it) !in musicasComuns.map(chave) }
        for (i in 0 until maxOf(restoEu.size, restoAmigo.size)) { restoEu.getOrNull(i)?.let(::add); restoAmigo.getOrNull(i)?.let(::add) }
    }.filter { it.videoId != null }.distinctBy(chave).map { it.paraMusica() }
    return Comparacao(pontos, comuns, musicasComuns, mix)
}
