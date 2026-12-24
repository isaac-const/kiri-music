package com.isaacconst.kiri.tocador

import android.net.Uri
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.letras.Romaji
import java.io.File

/** Baixada ou do aparelho toca do arquivo; senão, pelo YouTube Music. */
fun Musica.paraItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(
        (Armazem.baixada(videoId)?.arquivo ?: arquivo)?.let { if (it.startsWith("/")) Uri.fromFile(File(it)) else it.toUri() }
            ?: FonteYt.uri(videoId!!),
    )
    .setMediaMetadata(
        MediaMetadata.Builder().setTitle(titulo).setArtist(artista).setArtworkUri(capaUrl?.toUri()).comNomeLido(titulo, artista).build(),
    )
    .build()

/**
 * O romaji vai no nome de exibição, que os controles de mídia do Android mostram; o título continua o original,
 * porque é com ele que o app reconstrói a música e procura a letra.
 */
fun MediaMetadata.Builder.comNomeLido(titulo: String, artista: String): MediaMetadata.Builder {
    val lido = Romaji.paraMostrar(titulo, artista)
    return if (lido == titulo) this else setDisplayTitle(lido).setSubtitle(artista)
}
