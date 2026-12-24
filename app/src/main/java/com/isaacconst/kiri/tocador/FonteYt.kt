package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.tr
import android.net.Uri
import androidx.media3.common.C
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import com.metrolist.innertubex.extraction.ExtractedStream
import kotlinx.coroutines.runBlocking

/**
 * Fonte de dados para endereços `kiri-yt://ID_DO_VIDEO`. Descobre o áudio real com o [Extrator]
 * e baixa em pedaços com faixa de bytes fechada, porque o YouTube corta ou limita a velocidade
 * de pedidos sem fim definido.
 */
@OptIn(UnstableApi::class)
class FonteYt : DataSource {
    class Fabrica : DataSource.Factory {
        override fun createDataSource(): DataSource = FonteYt()
    }

    companion object {
        const val ESQUEMA = "kiri-yt"
        private const val PEDACO_PADRAO = 1L shl 20
        fun uri(videoId: String): Uri = Uri.parse("$ESQUEMA://$videoId")
    }

    private var uri: Uri? = null
    private var videoId = ""
    private var fluxo: ExtractedStream? = null
    private var atual: DataSource? = null
    private var posicao = 0L
    private var restante = C.LENGTH_UNSET.toLong()
    private var fimDoPedaco = 0L

    override fun addTransferListener(transferListener: TransferListener) = Unit

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        videoId = dataSpec.uri.host ?: error(tr("Música sem ID"))
        posicao = dataSpec.position
        try {
            return abrir(dataSpec)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            // Endereço vencido ou recusado: pede outro uma vez.
            Extrator.esquecer(videoId)
        }
        try {
            return abrir(dataSpec)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            // Recusado de novo: renova a sessão antes da última tentativa.
            if (!Extrator.renovar()) throw e
            return abrir(dataSpec)
        }
    }

    private fun abrir(dataSpec: DataSpec): Long {
        val s = runBlocking { Extrator.resolver(videoId) }
        fluxo = s
        val total = s.contentLengthBytes
        restante = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            total != null -> total - posicao
            else -> C.LENGTH_UNSET.toLong()
        }
        abrirPedaco()
        return restante
    }

    private fun abrirPedaco() {
        val s = fluxo ?: return
        atual?.close()
        val tamanho = s.rangeChunkSizeBytes.takeIf { it > 0 } ?: PEDACO_PADRAO
        val limite = if (restante == C.LENGTH_UNSET.toLong()) tamanho else minOf(tamanho, restante)
        fimDoPedaco = posicao + limite
        val fonte = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15_000).setReadTimeoutMs(15_000)
            .setDefaultRequestProperties(s.headers).createDataSource()
        fonte.open(DataSpec.Builder().setUri(s.audioUrl).setPosition(posicao).setLength(limite).build())
        atual = fonte
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (restante == 0L) return C.RESULT_END_OF_INPUT
        val fonte = atual ?: return C.RESULT_END_OF_INPUT
        val pedir = if (restante == C.LENGTH_UNSET.toLong()) length else minOf(length.toLong(), restante).toInt()
        val lidos = fonte.read(buffer, offset, pedir)
        if (lidos == C.RESULT_END_OF_INPUT) {
            // Acabou o pedaço: se ainda falta, abre o próximo.
            if (posicao < fimDoPedaco) return C.RESULT_END_OF_INPUT
            abrirPedaco()
            return read(buffer, offset, length)
        }
        posicao += lidos
        if (restante != C.LENGTH_UNSET.toLong()) restante -= lidos
        return lidos
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        atual?.close()
        atual = null
    }
}
