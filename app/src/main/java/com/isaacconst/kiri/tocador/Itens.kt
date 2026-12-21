package com.isaacconst.kiri.tocador

import android.net.Uri
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import java.io.File

/** Baixada ou do aparelho toca do arquivo; senão, pelo YouTube Music. */
fun Musica.paraItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(
        (Armazem.baixada(videoId)?.arquivo ?: arquivo)?.let { if (it.startsWith("/")) Uri.fromFile(File(it)) else it.toUri() }
            ?: FonteYt.uri(videoId!!),
    )
    .setMediaMetadata(
        MediaMetadata.Builder().setTitle(titulo).setArtist(artista).setArtworkUri(capaUrl?.toUri()).build(),
    )
    .build()
