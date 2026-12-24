package com.isaacconst.kiri.dados

import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.idioma.txt
import androidx.annotation.DrawableRes

/** Uma linha da letra sincronizada: o texto original, a leitura em romaji e a tradução. */
data class LinhaLetra(val inicioMs: Long, val kana: String, val romaji: String, val traducao: String)

/** Um artista de uma música; o id é o da página dele no YouTube Music e pode faltar. */
data class ArtistaRef(val nome: String, val id: String? = null)

data class Musica(
    val id: String,
    val titulo: String,
    val artista: String,
    @param:DrawableRes val capa: Int,
    val duracaoMs: Long,
    val letra: List<LinhaLetra> = emptyList(),
    val fonteLetra: String = "",
    /** Título em romaji, para achar a música buscando sem teclado japonês. */
    val tituloRomaji: String = "",
    /** ID do vídeo no YouTube Music. Músicas sem ele são exemplos e tocam de mentira. */
    val videoId: String? = null,
    /** Capa vinda da internet; quando existe, vale no lugar de [capa]. */
    val capaUrl: String? = null,
    /** Arquivo no aparelho (content:// ou caminho): música do celular ou baixada. Toca sem internet. */
    val arquivo: String? = null,
    /** Os artistas com o id da página de cada um (vem do YouTube Music). */
    val artistas: List<ArtistaRef> = emptyList(),
    /** Marcada como explícita no YouTube Music. */
    val explicita: Boolean = false,
    /** Identifica esta música dentro de uma playlist do YouTube Music; é preciso para tirá-la de lá. */
    val setVideoId: String? = null,
) {
    /**
     * Artistas cuja página dá para abrir: os do YouTube Music ou, sem eles (histórico antigo, fila
     * restaurada), os nomes separados do texto, que o app procura pelo nome.
     */
    val artistasParaAbrir: List<ArtistaRef> get() = artistas.ifEmpty {
        artista.split(",", "&", " e ", " x ").map { it.trim() }.filter { it.isNotEmpty() }.distinct().map { ArtistaRef(it) }
    }

    /** Dá para tocar de verdade (não é exemplo). */
    val tocavel: Boolean get() = videoId != null || arquivo != null

    /** Chave da capa para guardar a cor semente tirada dela. */
    val chaveCapa: String get() = capaUrl ?: "res:$capa"
}

/** De onde vem a playlist: aparece como selo no canto da capa na Biblioteca. */
enum class Origem(private val pt: String) {
    YtMusic("YT Music"), NoApp(txt("No app")), Baixada(txt("Baixada"));

    val rotulo: String get() = tr(pt)
}

data class Playlist(
    val nome: String,
    val detalhe: String,
    @param:DrawableRes val capa: Int,
    val origem: Origem,
    val musicas: Int,
    /** ID da playlist no YouTube Music ("LM" é a de músicas marcadas com Gostei). */
    val id: String? = null,
    val capaUrl: String? = null,
    /** Quem criou (nome do canal), para saber quais playlists da biblioteca são da própria conta. */
    val autor: String? = null,
) {
    /** A playlist é da conta [nome] (dá para adicionar músicas, renomear e apagar). */
    fun ehDe(nome: String?): Boolean = nome != null && id != null && (autor.equals(nome, ignoreCase = true) || detalhe.contains(nome, ignoreCase = true))
}

data class Mix(val numero: Int, val nome: String, val artistas: String, @param:DrawableRes val capa: Int)

data class Artista(val nome: String, @param:DrawableRes val foto: Int)

/** Conta do YouTube Music conectada. */
data class ContaYt(val nome: String, val email: String?, val foto: String?)

data class Atalho(val nome: String, @param:DrawableRes val capa: Int?)

enum class TipoItem { Musica, Album, Playlist, Artista, Podcast }

/** Um cartão vindo do YouTube Music: música, álbum, playlist ou artista. */
data class ItemYt(
    val tipo: TipoItem,
    val id: String,
    val titulo: String,
    val subtitulo: String,
    val capaUrl: String?,
    val musica: Musica? = null,
)

/** [maisId]: a playlist com a lista completa, quando a seção mostra só o começo. */
data class SecaoYt(val titulo: String, val itens: List<ItemYt>, val maisId: String? = null)
data class Clima(val titulo: String, val id: String, val params: String?, val cor: Long?)
data class GrupoClimas(val titulo: String, val itens: List<Clima>)
data class ChipYt(val titulo: String, val params: String?)
data class PaginaInicio(val chips: List<ChipYt>, val secoes: List<SecaoYt>)
data class PaginaArtista(val nome: String, val foto: String?, val detalhe: String?, val secoes: List<SecaoYt>)

/** Playlist criada no app (à mão). */
data class PlaylistApp(val id: String, val nome: String, val musicas: List<Musica>, val origem: Origem = Origem.NoApp)
