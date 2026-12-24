package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.tr
import android.content.Context
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.yt.Yt

/**
 * O que o Android Auto, o Assistente e o Bluetooth do carro veem ao navegar pelo Kiri: poucas pastas
 * com listas curtas, porque no carro não dá para ficar procurando.
 */
object ArvoreMidia {
    const val RAIZ = "kiri:raiz"
    const val RECENTES = "kiri:recentes"
    const val GOSTEI = "kiri:gostei"
    const val PLAYLISTS = "kiri:playlists"
    const val BAIXADAS = "kiri:baixadas"
    private const val PLAYLIST_APP = "kiri:pl:app:"
    private const val PLAYLIST_YT = "kiri:pl:yt:"
    private const val LIMITE = 100

    /** Músicas já mostradas, para achar a música certa quando o carro pede só o id dela. */
    private val conhecidas = LinkedHashMap<String, Musica>()
    /** As últimas listas de músicas mostradas: tocar uma delas enfileira o resto da lista, como no app. */
    private val listas = ArrayDeque<List<Musica>>()

    /** A lista mostrada mais recentemente que tem a música [id]; nula se o carro não viu essa música numa lista. */
    fun listaDe(id: String): List<Musica>? = synchronized(listas) { listas.lastOrNull { l -> l.any { it.id == id } } }

    fun pasta(id: String, titulo: String): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(titulo).setIsBrowsable(true).setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build(),
        )
        .build()

    fun faixa(m: Musica): MediaItem = MediaItem.Builder()
        .setMediaId(m.id)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(m.titulo).setArtist(m.artista).setArtworkUri(m.capaUrl?.toUri())
                .setIsBrowsable(false).setIsPlayable(true).setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC).comNomeLido(m.titulo, m.artista).build(),
        )
        .build()

    fun raiz(): MediaItem = pasta(RAIZ, "Kiri Music")

    /** Pastas e músicas que cabem num carro: só o que dá para tocar. */
    private fun faixas(lista: List<Musica>): List<MediaItem> {
        val tocaveis = lista.filter { it.videoId != null || it.arquivo != null }.distinctBy { it.id }.take(LIMITE)
        synchronized(conhecidas) {
            tocaveis.forEach { conhecidas[it.id] = it }
            while (conhecidas.size > 600) conhecidas.remove(conhecidas.keys.first())
        }
        synchronized(listas) {
            listas.addLast(tocaveis)
            while (listas.size > 8) listas.removeFirst()
        }
        return tocaveis.map(::faixa)
    }

    /** O conteúdo da pasta [pai]; nulo se a pasta não existe. */
    suspend fun filhos(ctx: Context, pai: String): List<MediaItem>? {
        Armazem.iniciar(ctx)
        return when {
            pai == RAIZ -> {
                Yt.iniciar(ctx)
                buildList {
                    add(pasta(RECENTES, tr("Tocadas recentemente")))
                    if (Yt.conta.value != null) add(pasta(GOSTEI, tr("Gostei")))
                    add(pasta(PLAYLISTS, tr("Playlists")))
                    add(pasta(BAIXADAS, tr("Baixadas")))
                }
            }
            pai == RECENTES -> faixas(Armazem.recentes.value)
            pai == BAIXADAS -> faixas(Armazem.baixadas.value)
            pai == GOSTEI -> { Yt.iniciar(ctx); if (Yt.conta.value == null) emptyList() else faixas(runCatching { Yt.curtidas(LIMITE) }.getOrDefault(emptyList())) }
            pai == PLAYLISTS -> {
                val doApp = Armazem.playlists.value.filter { it.musicas.isNotEmpty() }.map { pasta(PLAYLIST_APP + it.id, it.nome) }
                Yt.iniciar(ctx)
                val daConta = if (Yt.conta.value == null) emptyList() else
                    runCatching { Yt.playlists() }.getOrDefault(emptyList()).mapNotNull { p -> p.id?.let { pasta(PLAYLIST_YT + it, p.nome) } }
                doApp + daConta
            }
            pai.startsWith(PLAYLIST_APP) -> {
                val id = pai.removePrefix(PLAYLIST_APP)
                Armazem.playlists.value.firstOrNull { it.id == id }?.let { faixas(it.musicas) }
            }
            pai.startsWith(PLAYLIST_YT) -> { Yt.iniciar(ctx); faixas(runCatching { Yt.musicasDaPlaylist(pai.removePrefix(PLAYLIST_YT), LIMITE) }.getOrDefault(emptyList())) }
            else -> null
        }
    }

    /** O item [id] (pasta ou música), para o carro pedir um só. */
    fun item(id: String): MediaItem? = when (id) {
        RAIZ -> raiz()
        RECENTES -> pasta(RECENTES, tr("Tocadas recentemente"))
        GOSTEI -> pasta(GOSTEI, tr("Gostei"))
        PLAYLISTS -> pasta(PLAYLISTS, tr("Playlists"))
        BAIXADAS -> pasta(BAIXADAS, tr("Baixadas"))
        else -> achar(id)?.let(::faixa)
    }

    /** A música [id], dentre as que o carro já viu e as guardadas no aparelho. */
    fun achar(id: String): Musica? = synchronized(conhecidas) { conhecidas[id] }
        ?: Armazem.baixadas.value.firstOrNull { it.id == id }
        ?: Armazem.recentes.value.firstOrNull { it.id == id }
        ?: Armazem.playlists.value.firstNotNullOfOrNull { p -> p.musicas.firstOrNull { it.id == id } }
        ?: Armazem.historico.value.firstOrNull { it.musica.id == id }?.musica
}
