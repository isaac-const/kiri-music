package com.isaacconst.kiri.tocador

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.session.CacheBitmapLoader
import com.google.common.util.concurrent.ListenableFuture
import com.isaacconst.kiri.meme.ManoelGomes

/** O carregador de imagens da notificação e da tela de bloqueio, trocando a capa no modo Manoel Gomes. */
@UnstableApi
class CapaDaNotificacao(contexto: Context, private val base: BitmapLoader = CacheBitmapLoader(DataSourceBitmapLoader.Builder(contexto).build())) : BitmapLoader by base {
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = base.loadBitmap(ManoelGomes.foto(uri))

    override fun loadBitmapFromMetadata(metadata: androidx.media3.common.MediaMetadata): ListenableFuture<Bitmap>? =
        metadata.artworkUri?.let(::loadBitmap) ?: base.loadBitmapFromMetadata(metadata)
}
