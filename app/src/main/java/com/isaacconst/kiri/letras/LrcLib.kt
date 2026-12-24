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
    /** [b] é o título e o artista já limpos; [folgaMs] é quanto a duração pode diferir. */
    suspend fun buscar(b: BuscaLetra, duracaoMs: Long, folgaMs: Long): List<LinhaLetra> = withContext(Dispatchers.IO) {
        val tentativas = listOf(
            listOfNotNull("track_name" to b.titulo, ("artist_name" to b.artista).takeIf { b.artista.isNotBlank() }),
            listOf("q" to "${b.titulo} ${b.artista}".trim()),
        )
        for (params in tentativas) {
            val achadas = runCatching { pedir(params) }.getOrDefault(emptyList())
            fun texto(o: JsonObject, k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
            val melhor = Lrc.melhor(
                achadas.filter { texto(it, "syncedLyrics").isNotBlank() }, b, duracaoMs, folgaMs,
                { texto(it, "trackName") }, { texto(it, "artistName") },
                { ((it["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000).toLong() },
            )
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

/** Um jeito de procurar a letra. Artista vazio: procura só pelo título. */
data class BuscaLetra(val titulo: String, val artista: String)

/** Leitura de arquivos LRC e limpeza de títulos, comum a todas as fontes. */
object Lrc {
    private val marca = Regex("""\[(\d+):(\d+)(?:[.:](\d+))?]""")

    private val etiquetas = Regex("""【[^】]*】|〖[^〗]*〗|\[[^\]]*]|\([^)]*\)|（[^）]*）""")
    private val sobras = Regex("""(?i)\b(official\s+(music\s+video|video|audio|mv)|official|music\s+video|lyric\s+video|m/?v)\b|\s(feat|ft)\.\s.*$""")
    private val aspas = Regex("""「([^」]+)」|『([^』]+)』""")
    private val obra = Regex("""(アニメ|映画|ドラマ|ゲーム)\s*$""")
    private val barra = Regex("""\s+/\s+|\s*[|｜／]\s*""")
    private val traco = Regex("""\s+[-–—]\s+""")
    private val enfeites = setOf("cover", "lyrics", "full", "audio", "video")

    /**
     * Do mais provável ao mais solto. Título de vídeo vem como "Artista - Música", "Artista「Música」" ou
     * cheio de etiquetas; os bancos de letras só conhecem o nome da música.
     */
    fun buscas(titulo: String, artista: String): List<BuscaLetra> {
        val dono = primeiroArtista(artista)
        val limpo = titulo.replace(etiquetas, " ").replace(sobras, " ").replace(Regex("""\s+"""), " ").trim().ifEmpty { titulo.trim() }
        // Aspas japonesas costumam marcar o nome da música, menos quando marcam o anime ou o filme.
        val citado = aspas.findAll(limpo).firstOrNull { !obra.containsMatchIn(limpo.substring(0, it.range.first)) }
            ?.let { (it.groupValues[1] + it.groupValues[2]).trim() }
        // Com várias barras, vale o trecho "Artista - Música"; sem traço, cada trecho é um lado.
        val blocos = limpo.split(barra)
            .map { bloco -> bloco.split(traco).map { it.trim() }.filter { it.isNotEmpty() && it.lowercase() !in enfeites } }
            .filter { it.isNotEmpty() }
        val partes = blocos.firstOrNull { it.size >= 2 } ?: blocos.map { it.first() }
        val achadas = when {
            citado != null -> listOf(BuscaLetra(citado, dono))
            partes.size < 2 -> listOf(BuscaLetra(partes.firstOrNull() ?: limpo, dono))
            mesmoNome(partes[0], dono) -> listOf(BuscaLetra(partes[1], dono))
            mesmoNome(partes[1], dono) -> listOf(BuscaLetra(partes[0], dono))
            // Canal que não é o artista: pode ser "Música - complemento" ou "Artista - Música".
            else -> listOf(BuscaLetra(partes[0], dono), BuscaLetra(partes[1], partes[0]))
        }
        return (achadas + BuscaLetra(achadas.first().titulo, "")).distinct()
    }

    private fun normal(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun mesmoNome(a: String, b: String): Boolean {
        val x = normal(a)
        val y = normal(b)
        return x.isNotEmpty() && y.isNotEmpty() && (x.contains(y) || y.contains(x))
    }

    private fun mesmoTitulo(achado: String, procurado: String): Boolean {
        val x = normal(achado.replace(etiquetas, " ").replace(sobras, " "))
        val y = normal(procurado)
        val (curto, longo) = if (x.length < y.length) x to y else y to x
        return curto.isNotEmpty() && (curto == longo || curto.length >= 5 && curto in longo)
    }

    private fun oriental(s: String) = s.any { it.code >= 0x2E80 }

    /** Quanto um resultado parece ser a música procurada; 0 é outra música. */
    fun nota(b: BuscaLetra, titulo: String, artista: String, diferencaMs: Long): Int {
        val mesmaMusica = mesmoTitulo(titulo, b.titulo)
        if (b.artista.isBlank()) return if (mesmaMusica) 1 else 0
        val mesmoArtista = mesmoNome(artista, b.artista)
        return when {
            mesmaMusica && mesmoArtista -> 3
            // Mesmo artista escrito em outro alfabeto (Yorushika e ヨルシカ).
            mesmaMusica && oriental(artista) != oriental(b.artista) -> 2
            // Título traduzido (Idol e アイドル): só com a duração quase igual.
            mesmoArtista && diferencaMs < 3_000 -> 1
            else -> 0
        }
    }

    /** O resultado mais parecido e, entre iguais, o de duração mais próxima. */
    fun <T> melhor(itens: List<T>, b: BuscaLetra, duracaoMs: Long, folgaMs: Long, titulo: (T) -> String, artista: (T) -> String, duracao: (T) -> Long): T? =
        itens.mapNotNull { item ->
            val dif = if (duracaoMs <= 0) 0 else abs(duracao(item) - duracaoMs)
            if (dif >= folgaMs && duracaoMs > 0) return@mapNotNull null
            val n = nota(b, titulo(item), artista(item), if (duracaoMs <= 0) Long.MAX_VALUE else dif)
            if (n == 0) null else Triple(item, n, dif)
        }.minWithOrNull(compareBy<Triple<T, Int, Long>> { -it.second }.thenBy { it.third })?.first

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
