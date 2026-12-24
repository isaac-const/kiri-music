package com.isaacconst.kiri.letras

import com.isaacconst.kiri.dados.LinhaLetra
import com.isaacconst.kiri.yt.Yt
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.math.abs

/**
 * Letras do NetEase Cloud Music. Muitas músicas japonesas vêm com romaji pronto (`romalrc`),
 * sílaba por sílaba, além da letra original.
 */
object NetEase {
    private val creditos = Regex("""^\s*(作词|作曲|编曲|制作|监制|混音|和声|吉他|贝斯|鼓|弦乐|录音|母带|出品|演唱|原唱|Lyricist|Composer|Arranger)\s*[:：]""")

    suspend fun buscar(b: BuscaLetra, duracaoMs: Long, folgaMs: Long): List<LinhaLetra> = withContext(Dispatchers.IO) {
        val busca = pedir("https://music.163.com/api/search/get", "s" to "${b.titulo} ${b.artista}".trim(), "type" to "1", "limit" to "10")
        val musicas = (busca["result"] as? JsonObject)?.get("songs") as? JsonArray ?: return@withContext emptyList()
        val escolhida = Lrc.melhor(
            musicas.map { it.jsonObject }, b, duracaoMs, folgaMs,
            { it["name"]?.jsonPrimitive?.content.orEmpty() },
            { m -> (m["artists"] as? JsonArray)?.joinToString(", ") { it.jsonObject["name"]?.jsonPrimitive?.content.orEmpty() }.orEmpty() },
            { it["duration"]?.jsonPrimitive?.longOrNull ?: 0 },
        ) ?: return@withContext emptyList()
        val id = escolhida["id"]!!.jsonPrimitive.content
        val letra = pedir("https://music.163.com/api/song/lyric", "id" to id, "lv" to "1", "tv" to "-1", "rv" to "-1")
        fun campo(k: String) = ((letra[k] as? JsonObject)?.get("lyric"))?.jsonPrimitive?.content.orEmpty()
        val original = Lrc.ler(campo("lrc")).filterNot { creditos.containsMatchIn(it.kana) }
        if (original.isEmpty()) return@withContext emptyList()
        val romaji = Lrc.ler(campo("romalrc"))
        original.map { l ->
            val r = romaji.minByOrNull { abs(it.inicioMs - l.inicioMs) }?.takeIf { abs(it.inicioMs - l.inicioMs) < 150 }
            l.copy(romaji = r?.kana?.let(::juntarSilabas).orEmpty())
        }
    }

    /** O romaji vem separado por sílaba ("a me no ni o i"); aqui só normaliza os espaços. */
    private fun juntarSilabas(s: String): String = s.replace(Regex("""\s+"""), " ").trim()

    private suspend fun pedir(url: String, vararg params: Pair<String, String>): JsonObject {
        val r = Yt.http.get(url) {
            header("User-Agent", "Mozilla/5.0")
            header("Referer", "https://music.163.com")
            params.forEach { (k, v) -> parameter(k, v) }
        }
        return Json.parseToJsonElement(r.bodyAsText()).jsonObject
    }
}
