package com.isaacconst.kiri.yt

import com.isaacconst.kiri.dados.Musica
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.searchPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max

/**
 * Acha o clipe oficial de uma música. O YouTube Music guarda o áudio e o clipe como vídeos diferentes e
 * a resposta pública não liga um ao outro, então o app busca por vídeos e só aceita um resultado que seja
 * claramente o clipe da mesma música (clipe oficial, mesmo título, mesmo artista, duração parecida).
 * Na dúvida, não mostra nada: um clipe de outra música é pior do que nenhum.
 */
object Clipes {
    data class Candidato(val id: String, val titulo: String, val artistas: List<String>, val duracaoS: Int?, val oficial: Boolean)

    /** Música id -> clipe achado ("" quando não há), só durante a sessão. */
    private val achados = ConcurrentHashMap<String, String>()

    /** O ID do vídeo do clipe, ou null se esta música não tem um (ou se a busca falhou). */
    suspend fun achar(m: Musica): String? = withContext(Dispatchers.IO) {
        achados[m.id]?.let { return@withContext it.ifEmpty { null } }
        val artistas = m.artistas.map { it.nome }.ifEmpty { separarArtistas(m.artista) }
        // Com "MV" a busca traz o clipe oficial mais para cima; sem ele, ela às vezes prefere outras versões. Vale o primeiro que servir.
        for (consulta in listOf("${m.titulo} ${m.artista} MV", "${m.titulo} ${m.artista}")) {
            val itens = Yt.innerTube.searchPage(consulta, SearchFilter.VIDEOS).items
            val candidatos = itens.filterIsInstance<SongItem>().map {
                Candidato(it.id, it.title, it.artists.map { a -> a.name }, it.durationSeconds, it.musicVideoType == TIPO_CLIPE)
            }
            val id = escolher(m.titulo, artistas, (m.duracaoMs / 1000).toInt(), m.videoId, candidatos)
            if (id != null) { achados[m.id] = id; return@withContext id }
        }
        achados[m.id] = ""
        null
    }

    private const val TIPO_CLIPE = "MUSIC_VIDEO_TYPE_OMV"

    /** O primeiro resultado que é o clipe oficial desta música, ou null. */
    fun escolher(titulo: String, artistas: List<String>, duracaoS: Int?, videoIdDaMusica: String?, candidatos: List<Candidato>): String? {
        val bons = candidatos.filter {
            it.oficial && tituloBate(titulo, it.titulo) && !outraVersao(titulo, it.titulo) && artistaBate(artistas, it.artistas) && duracaoBate(duracaoS, it.duracaoS)
        }
        // Se o próprio vídeo da música já é o clipe, não precisa trocar nada.
        return bons.firstOrNull { it.id == videoIdDaMusica }?.id ?: bons.firstOrNull()?.id
    }

    /** Minúsculas, sem o que está entre parênteses ou colchetes ("Official Video", "MV") e sem pontuação. */
    internal fun normalizar(s: String): String {
        val n = Normalizer.normalize(s, Normalizer.Form.NFKC).lowercase()
        return n.replace(Regex("[(\\[{\\u3010\\u300c\\u300e].*?[)\\]}\\u3011\\u300d\\u300f]"), " ")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
    }

    /** O título inteiro e cada pedaço dele separado por " - " ou "/", já normalizados ("晴る - Sunny" vale "晴る" e "sunny"). */
    private fun nomesDoTitulo(titulo: String): List<String> =
        (titulo.split(Regex("\\s[-\\u2013\\u2014/|]\\s")) + titulo).map(::normalizar).filter { it.length >= 2 }.distinct()

    /** [a] aparece em [b] como palavra inteira (ou frase inteira), não como pedaço de outra palavra. */
    private fun contem(b: String, a: String) = " $b ".contains(" $a ")

    internal fun tituloBate(titulo: String, doVideo: String): Boolean {
        val v = normalizar(doVideo)
        if (v.isEmpty()) return false
        return nomesDoTitulo(titulo).any { contem(v, it) } || nomesDoTitulo(doVideo).any { contem(normalizar(titulo), it) }
    }

    /** Palavras que mostram que o vídeo é outra gravação ou outro tipo de vídeo (o som seria diferente do da música). */
    private val MARCAS_DE_OUTRA_VERSAO = listOf(
        "live", "first take", "acoustic", "unplugged", "session", "cover", "remix", "instrumental", "karaoke", "lyric", "lyrics",
        "audio", "visualizer", "sped up", "slowed", "nightcore", "reverb", "8d", "tiktok", "reaction", "dance practice",
        "ライブ", "カバー", "カラオケ", "リミックス", "歌詞", "歌ってみた", "弾いてみた", "踊ってみた", "リリックビデオ",
    )

    /** O título do vídeo traz uma dessas marcas (mesmo entre parênteses) que o título da música não tem. */
    internal fun outraVersao(titulo: String, doVideo: String): Boolean {
        fun limpo(s: String) = " " + Normalizer.normalize(s, Normalizer.Form.NFKC).lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim() + " "
        val v = limpo(doVideo)
        val t = limpo(titulo)
        return MARCAS_DE_OUTRA_VERSAO.any { m ->
            val ascii = m.all { it.code < 128 }
            val padrao = if (ascii) " $m " else m
            v.contains(padrao) && !t.contains(padrao)
        }
    }

    internal fun separarArtistas(s: String): List<String> =
        s.split(Regex("\\s*(,|&|\\sx\\s|\\sfeat\\.?\\s)\\s*")).map { it.trim() }.filter { it.isNotEmpty() }

    internal fun artistaBate(da: List<String>, doVideo: List<String>): Boolean {
        val a = da.map(::normalizar).filter { it.isNotEmpty() }
        val v = doVideo.map(::normalizar).filter { it.isNotEmpty() }
        if (a.isEmpty() || v.isEmpty()) return true
        return a.any { x -> v.any { y -> contem(x, y) || contem(y, x) } }
    }

    /** Clipes costumam ter introdução; aceita até 20% (ou 25 segundos) de diferença. */
    internal fun duracaoBate(musicaS: Int?, videoS: Int?): Boolean {
        if (musicaS == null || videoS == null || musicaS <= 0 || videoS <= 0) return true
        return abs(musicaS - videoS) <= max(25, musicaS / 5)
    }
}
