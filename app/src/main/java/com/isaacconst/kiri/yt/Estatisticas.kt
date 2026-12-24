package com.isaacconst.kiri.yt

import androidx.compose.runtime.mutableStateMapOf
import com.isaacconst.kiri.idioma.Textos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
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
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/** O que o YouTube mostra de uma música na página dela: visualizações e curtidas. Qualquer parte pode faltar. */
data class EstatVideo(val visualizacoes: Long?, val curtidas: Long?) {
    companion object {
        /** O número curto que vai ao lado do ícone, no idioma do app: "523", "84,5 mil", "17 mi", "1.8B". */
        fun curto(n: Long): String {
            val idioma = Textos.atual
            fun uma(x: Double) = if (x >= 100 || (x * 10).roundToInt() % 10 == 0) x.roundToInt().toString() else String.format(Textos.locale, "%.1f", x)
            val (mil, milhao, bilhao) = when (idioma) { "en" -> Triple("K", "M", "B"); "es" -> Triple(" mil", " M", " mil M"); else -> Triple(" mil", " mi", " bi") }
            return when {
                n < 1_000 -> "$n"
                n < 999_500 -> uma(n / 1_000.0) + mil
                n < 999_500_000 -> uma(n / 1e6) + milhao
                else -> uma(n / 1e9) + bilhao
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
    /** Observável pela tela: cada linha de música lê o seu número daqui e se redesenha quando ele chega. */
    val vistas = mutableStateMapOf<String, EstatVideo>()
    private val semNumeros = ConcurrentHashMap.newKeySet<String>()
    /** Uma lista na tela pede várias músicas de uma vez; no máximo 3 pedidos andam juntos. */
    private val vaga = Semaphore(3)

    private val pausa = Pausa()

    /** Só o que o app lê da página: a resposta cai de uns 75 KB para menos de 1 KB, o que permite mostrar em listas. */
    private const val PARTE = "contents.twoColumnWatchNextResults.results.results.contents.videoPrimaryInfoRenderer"
    private const val CAMPOS = "$PARTE.viewCount,$PARTE.videoActions.menuRenderer.topLevelButtons.segmentedLikeDislikeButtonViewModel" +
        ".likeButtonViewModel.likeButtonViewModel.toggleButtonViewModel.toggleButtonViewModel.defaultButtonViewModel.buttonViewModel.title"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun buscar(videoId: String): EstatVideo? {
        vistas[videoId]?.let { return it }
        if (videoId in semNumeros) return null
        return vaga.withPermit {
            vistas[videoId] ?: if (pausa.ativa) null else withContext(Dispatchers.IO) {
                // Falha de rede não marca a música: a próxima vez que ela aparecer tenta de novo.
                val texto = runCatching { pedir(videoId) }.onFailure { android.util.Log.w("KiriYt", "estatísticas: pedido falhou", it) }.getOrNull() ?: return@withContext null
                val e = ler(texto)
                if (e == null) { android.util.Log.w("KiriYt", "estatísticas: página sem números (${texto.length} caracteres)"); semNumeros.add(videoId) }
                else {
                    if (vistas.size > 1_500) vistas.clear()
                    vistas[videoId] = e
                }
                e
            }
        }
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
            setRequestProperty("X-Goog-FieldMask", CAMPOS)
            setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36")
        }
        try {
            con.outputStream.use { it.write(corpo.toByteArray()) }
            if (con.responseCode !in 200..299) { pausa.recusou(con.responseCode); error("HTTP ${con.responseCode}") }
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
