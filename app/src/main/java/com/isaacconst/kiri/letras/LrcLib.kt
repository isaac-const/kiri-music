package com.isaacconst.kiri.letras

import com.isaacconst.kiri.yt.Yt

import com.isaacconst.kiri.dados.LinhaLetra
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs

/** Letras sincronizadas do LrcLib (lrclib.net), um banco aberto e gratuito de arquivos LRC. */
object LrcLib {
    private const val API = "https://lrclib.net/api/search"
    suspend fun buscar(titulo: String, artista: String, duracaoMs: Long): List<LinhaLetra> = withContext(Dispatchers.IO) {
        val limpo = Lrc.limparTitulo(titulo)
        val tentativas = listOf(
            listOf("track_name" to limpo, "artist_name" to Lrc.primeiroArtista(artista)),
            listOf("q" to "$limpo ${Lrc.primeiroArtista(artista)}"),
        )
        for (params in tentativas) {
            val achadas = runCatching { pedir(params) }.getOrDefault(emptyList())
            val melhor = achadas
                .filter { it["syncedLyrics"]?.jsonPrimitive?.contentOrNull?.isNotBlank() == true }
                .minByOrNull { abs((it["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000 - duracaoMs) }
                ?.takeIf { duracaoMs <= 0 || abs((it["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000 - duracaoMs) < 15_000 }
            if (melhor != null) return@withContext Lrc.ler(melhor["syncedLyrics"]!!.jsonPrimitive.content)
        }
        emptyList()
    }

    private suspend fun pedir(params: List<Pair<String, String>>): List<JsonObject> {
        val r = Yt.http.get(API) {
            header("User-Agent", "KiriMusic/0.7.0")
            params.forEach { (k, v) -> parameter(k, v) }
        }
        return (Json.parseToJsonElement(r.bodyAsText()) as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
    }
}

/** Leitura de arquivos LRC e limpeza de títulos, comum a todas as fontes. */
object Lrc {
    private val marca = Regex("""\[(\d+):(\d+)(?:[.:](\d+))?]""")

    fun limparTitulo(t: String) = t.substringBefore(" - ").substringBefore(" (").substringBefore(" [").trim()
    fun primeiroArtista(a: String) = a.substringBefore(",").substringBefore("&").trim()

    /** Cada linha pode ter uma ou mais marcas de tempo [mm:ss.cc]. */
    fun ler(lrc: String): List<LinhaLetra> = lrc.lines().flatMap { linha ->
        val marcas = marca.findAll(linha).toList()
        if (marcas.isEmpty()) return@flatMap emptyList()
        val texto = linha.substring(marcas.last().range.last + 1).trim()
        marcas.map { m ->
            val (min, seg, frac) = m.destructured
            val ms = frac.padEnd(3, '0').take(3).toLongOrNull() ?: 0
            LinhaLetra(min.toLong() * 60_000 + seg.toLong() * 1000 + ms, texto, "", "")
        }
    }.filter { it.kana.isNotBlank() }.sortedBy { it.inicioMs }
}
