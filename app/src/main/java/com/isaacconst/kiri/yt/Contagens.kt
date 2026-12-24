package com.isaacconst.kiri.yt

import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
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

/** O YouTube respondeu "tráfego automatizado": insistir só piora e trava as listas, então espera cinco minutos. */
internal class Pausa {
    @Volatile private var ate = 0L
    val ativa: Boolean get() = System.currentTimeMillis() < ate
    fun recusou(codigo: Int) { if (codigo == 403 || codigo == 429) ate = System.currentTimeMillis() + 5 * 60_000 }
}

/**
 * Os números de muitas músicas num pedido só, para a descoberta não perguntar uma por uma (o YouTube recusa em
 * excesso): as views de uma lista inteira e, de reserva, as reproduções que a página do artista mostra, que somam
 * todas as versões e por isso nunca são menores. Pedidos anônimos, em inglês para os números virem num formato só.
 */
object Contagens {
    private val guardadas = ConcurrentHashMap<String, Map<String, Long>>()
    /** Depois de uma recusa do YouTube, fica um tempo sem pedir listas; a descoberta usa as reproduções. */
    private val listas = Pausa()
    private val json = Json { ignoreUnknownKeys = true }
    private val views = Regex("""^([\d.,]+[KMB]?) views?$""")
    private val reproducoes = Regex("""^([\d.,]+[KMB]?) plays?$""")

    /** Só o que interessa da lista: a resposta cai de uns 800 KB para 80 KB. */
    private const val LINHA = "contents.twoColumnBrowseResultsRenderer.tabs.tabRenderer.content.sectionListRenderer.contents.itemSectionRenderer.contents.lockupViewModel"
    private const val CAMPOS = "$LINHA.contentId,$LINHA.metadata.lockupMetadataViewModel.metadata"

    /** Id do vídeo para as views, de todas as músicas da lista [id] ("VL..."). Vazio quando não dá para saber. */
    suspend fun viewsDaLista(id: String): Map<String, Long> = guardar(id) {
        if (listas.ativa) emptyMap()
        else lerViews(pedir("www.youtube.com", "WEB", "2.20260101.00.00", id, CAMPOS, listas))
    }

    /** Id da música para as reproduções, das que aparecem na página [id] do artista. */
    suspend fun reproducoesDaPagina(id: String): Map<String, Long> = guardar(id) {
        lerReproducoes(pedir("music.youtube.com", "WEB_REMIX", "1.20260101.01.00", id, null, null))
    }

    private suspend fun guardar(chave: String, buscar: () -> Map<String, Long>): Map<String, Long> =
        guardadas[chave] ?: withContext(Dispatchers.IO) {
            runCatching(buscar)
                .onFailure { android.util.Log.w("KiriYt", "contagens: pedido falhou", it) }
                .getOrDefault(emptyMap())
                .also { if (it.isNotEmpty()) guardadas[chave] = it }
        }

    private fun pedir(site: String, cliente: String, versao: String, id: String, campos: String?, pausa: Pausa?): String {
        val corpo = buildJsonObject {
            putJsonObject("context") { putJsonObject("client") { put("clientName", cliente); put("clientVersion", versao); put("hl", "en"); put("gl", "US") } }
            put("browseId", id)
        }.toString()
        val con = (URL("https://$site/youtubei/v1/browse?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true
            connectTimeout = 8_000; readTimeout = 10_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Origin", "https://$site")
            campos?.let { setRequestProperty("X-Goog-FieldMask", it) }
            setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36")
        }
        try {
            con.outputStream.use { it.write(corpo.toByteArray()) }
            if (con.responseCode !in 200..299) { pausa?.recusou(con.responseCode); error("HTTP ${con.responseCode}") }
            return con.inputStream.use { String(it.readNBytes(4 shl 20), Charsets.UTF_8) }
        } finally { con.disconnect() }
    }

    internal fun lerViews(texto: String) = ler(texto, "lockupViewModel", "contentId", "content", views)

    internal fun lerReproducoes(texto: String) = ler(texto, "musicResponsiveListItemRenderer", "videoId", "text", reproducoes)

    /** Em cada [linha], o primeiro [chaveId] e o primeiro texto ([chaveTexto]) com cara de número. */
    private fun ler(texto: String, linha: String, chaveId: String, chaveTexto: String, formato: Regex): Map<String, Long> {
        val saida = HashMap<String, Long>()
        fun andar(e: JsonElement) {
            when (e) {
                is JsonObject -> {
                    val l = e[linha] as? JsonObject
                    if (l == null) e.values.forEach(::andar)
                    else {
                        val id = l.textos(chaveId).firstOrNull()
                        val n = l.textos(chaveTexto).firstNotNullOfOrNull { t -> formato.find(t)?.let { Estatisticas.numeroCurto(it.groupValues[1]) } }
                        if (id != null && n != null) saida[id] = n
                    }
                }
                is JsonArray -> e.forEach(::andar)
                else -> Unit
            }
        }
        andar(json.parseToJsonElement(texto))
        return saida
    }

    /** Todos os textos com esta [chave], em profundidade. */
    private fun JsonElement.textos(chave: String): Sequence<String> = sequence {
        when (this@textos) {
            is JsonObject -> for ((k, v) in this@textos) { if (k == chave && v is JsonPrimitive) yield(v.content) else yieldAll(v.textos(chave)) }
            is JsonArray -> for (v in this@textos) yieldAll(v.textos(chave))
            else -> Unit
        }
    }
}
