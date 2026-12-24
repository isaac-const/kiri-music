package com.isaacconst.kiri.dados

import com.isaacconst.kiri.idioma.tr
import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Músicas guardadas no próprio celular, lidas da biblioteca de mídia do Android. */
object Aparelho {
    suspend fun musicas(context: Context): List<Musica> = withContext(Dispatchers.IO) {
        val colunas = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.ALBUM_ID,
        )
        val lista = mutableListOf<Musica>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, colunas,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 30000", null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val album = c.getLong(4)
                lista += Musica(
                    id = "local:$id", titulo = c.getString(1) ?: tr("Sem título"),
                    artista = c.getString(2)?.takeIf { it != "<unknown>" } ?: tr("Artista desconhecido"),
                    capa = 0, duracaoMs = c.getLong(3), arquivo = uri.toString(),
                    capaUrl = "content://media/external/audio/albumart/$album",
                )
            }
        }
        lista
    }
}
