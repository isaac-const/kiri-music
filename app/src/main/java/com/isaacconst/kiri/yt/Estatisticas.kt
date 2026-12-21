package com.isaacconst.kiri.yt

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/** O que o YouTube mostra de uma música na página dela: visualizações e curtidas. Qualquer parte pode faltar. */
data class EstatVideo(val visualizacoes: Long?, val curtidas: Long?) {
    /** Texto curto e discreto para o player, por exemplo "17,4 mi de visualizações · 84,5 mil curtidas". */
    fun linha(): String = listOfNotNull(
        visualizacoes?.let { contagem(it, "visualização", "visualizações") },
        curtidas?.let { contagem(it, "curtida", "curtidas") },
    ).joinToString(" · ")

    companion object {
        private val br = Locale.forLanguageTag("pt-BR")

        /** "523 visualizações", "84,5 mil curtidas", "17,4 mi de visualizações" (mi e bi pedem "de"). */
        fun contagem(n: Long, singular: String, plural: String): String {
            fun curto(x: Double) = if (x >= 100 || (x * 10).roundToInt() % 10 == 0) x.roundToInt().toString() else String.format(br, "%.1f", x)
            return when {
                n == 1L -> "1 $singular"
                n < 1_000 -> "$n $plural"
                n < 1_000_000 -> "${curto(n / 1_000.0)} mil $plural"
                n < 1_000_000_000 -> "${curto(n / 1e6)} mi de $plural"
                else -> "${curto(n / 1e9)} bi de $plural"
            }
        }
    }
}

/**
 * Visualizações e curtidas de uma música, lidas da página pública do vídeo no YouTube. O pedido é anônimo
 * (sem conta nem cookies) e leva só o ID do vídeo, como o próprio ato de tocar. Se o YouTube mudar o formato, o
 * resultado some e o player não mostra nada.
 */
object Estatisticas {
    private val guardadas = ConcurrentHashMap<String, EstatVideo>()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun buscar(videoId: String): EstatVideo? = withContext(Dispatchers.IO) {
        guardadas[videoId]?.let { return@withContext it }
        val texto = runCatching { pedir(videoId) }.onFailure { android.util.Log.w("KiriYt", "estatísticas: pedido falhou", it) }.getOrNull() ?: return@withContext null
        val e = ler(texto) ?: run { android.util.Log.w("KiriYt", "estatísticas: página sem números (${texto.length} caracteres)"); return@withContext null }
        if (guardadas.size > 300) guardadas.clear()
        guardadas[videoId] = e
        e
    }

    private fun pedir(videoId: String): String {
        val corpo = buildJsonObject {
            putJsonObject("context") { putJsonObject("client") { put("clientName", "WEB"); put("clientVersion", "2.20250101.00.00"); put("hl", "en"); put("gl", "US") } }
            put("videoId", videoId)
        }.toString()
        val con = (URL("https://www.youtube.com/youtubei/v1/next?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true
            connectTimeout = 10_000; readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36")
        }
        try {
            con.outputStream.use { it.write(corpo.toByteArray()) }
            if (con.responseCode !in 200..299) error("HTTP ${con.responseCode}")
            return con.inputStream.use { String(it.readNBytes(3 shl 20), Charsets.UTF_8) }
        } finally { con.disconnect() }
    }

    /** Lê a resposta do YouTube (em inglês, para os números virem em formato fixo). Nulo se nada foi achado. */
    internal fun ler(texto: String): EstatVideo? {
        val raiz = runCatching { json.parseToJsonElement(texto) }.getOrNull() ?: return null
        val visualizacoes = raiz.achar("videoViewCountRenderer")?.let { it.achar("viewCount") ?: it }?.achar("simpleText")?.texto()?.let(::numero)
        // O botão de curtir aparece em mais de um lugar da página; vale o primeiro que traz o número.
        val curtidas = raiz.todos("likeButtonViewModel").firstNotNullOfOrNull { b ->
            b.achar("accessibilityText")?.texto()?.let(::numero) ?: b.achar("title")?.texto()?.let(::numeroCurto)
        }
        if (visualizacoes == null && curtidas == null) return null
        return EstatVideo(visualizacoes, curtidas)
    }

    /** O primeiro valor com esta chave, procurando em profundidade. */
    private fun JsonElement.achar(chave: String): JsonElement? = when (this) {
        is JsonObject -> this[chave] ?: values.firstNotNullOfOrNull { it.achar(chave) }
        is JsonArray -> firstNotNullOfOrNull { it.achar(chave) }
        else -> null
    }

    /** Todos os valores com esta chave, em profundidade. */
    private fun JsonElement.todos(chave: String): Sequence<JsonElement> = sequence {
        when (this@todos) {
            is JsonObject -> for ((k, v) in this@todos) { if (k == chave) yield(v); yieldAll(v.todos(chave)) }
            is JsonArray -> for (v in this@todos) yieldAll(v.todos(chave))
            else -> Unit
        }
    }

    private fun JsonElement.texto(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** "17,452,530 views" e "like this video along with 84,506 other people": os dígitos formam o número. */
    internal fun numero(t: String): Long? = t.filter { it.isDigit() }.takeIf { it.isNotEmpty() && it.length <= 12 }?.toLong()

    /** "84K", "1.2M", "2B": a forma curta que o botão mostra. */
    internal fun numeroCurto(t: String): Long? {
        val m = Regex("^\\s*([\\d.,]+)\\s*([KMB])?\\s*$", RegexOption.IGNORE_CASE).find(t) ?: return null
        val n = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        val k = when (m.groupValues[2].uppercase()) { "K" -> 1e3; "M" -> 1e6; "B" -> 1e9; else -> 1.0 }
        return (n * k).toLong()
    }
}
