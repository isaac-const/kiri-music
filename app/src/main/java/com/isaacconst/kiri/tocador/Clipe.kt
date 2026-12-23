package com.isaacconst.kiri.tocador

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.ForwardingExtractor
import androidx.media3.extractor.ForwardingTrackOutput
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.text.SubtitleParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/** Onde está o clipe da música que toca: desligado, sendo procurado, ou mostrando o vídeo do [player]. */
sealed interface EstadoClipe {
    data object Desligado : EstadoClipe
    data class Procurando(val musicaId: String) : EstadoClipe
    /** [sincronizado]: o vídeo já está a menos de meio segundo do áudio, então pode aparecer. */
    class Ligado(val musicaId: String, val player: ExoPlayer, val sincronizado: StateFlow<Boolean>) : EstadoClipe
}

/**
 * Lê o vídeo do clipe (WebM ou MP4) contando o tempo a partir do ponto em que o app abriu o fluxo (o `t` do endereço): nesse ponto o
 * relógio do vídeo vale 0, e o que vem antes (a volta ao último quadro-chave) fica com tempo negativo, que o player
 * decodifica sem mostrar. Assim o vídeo entra exatamente onde o áudio está, sem poder pular dentro do fluxo.
 */
@OptIn(UnstableApi::class)
private class ExtratorComInicio(base: Extractor, private val inicioUs: Long) : ForwardingExtractor(base) {
    override fun init(output: ExtractorOutput) {
        super.init(object : ExtractorOutput by output {
            override fun track(id: Int, type: Int): TrackOutput = object : ForwardingTrackOutput(output.track(id, type)) {
                override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, cryptoData: TrackOutput.CryptoData?) =
                    super.sampleMetadata(timeUs - inicioUs, flags, size, offset, cryptoData)
            }
        })
    }
}

/** Leitor de um trecho já no aparelho que começa no ponto [inicioMs] do clipe, para o relógio dele valer 0 ali. */
@OptIn(UnstableApi::class)
internal fun extratoresDoClipe(inicioMs: Long, mp4: Boolean) = ExtractorsFactory {
    arrayOf<Extractor>(
        ExtratorComInicio(
            if (mp4) FragmentedMp4Extractor(SubtitleParser.Factory.UNSUPPORTED) else MatroskaExtractor(SubtitleParser.Factory.UNSUPPORTED),
            inicioMs * 1000,
        ),
    )
}

@OptIn(UnstableApi::class)
private object ExtratoresDoClipe : ExtractorsFactory {
    override fun createExtractors(): Array<Extractor> = createExtractors(Uri.EMPTY, emptyMap())
    override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>): Array<Extractor> =
        arrayOf(
            ExtratorComInicio(
                if (FonteSabrVideo.ehMp4(uri)) FragmentedMp4Extractor(SubtitleParser.Factory.UNSUPPORTED) else MatroskaExtractor(SubtitleParser.Factory.UNSUPPORTED),
                FonteSabrVideo.inicioDe(uri) * 1000,
            ),
        )
}

/**
 * O vídeo do clipe toca num player à parte, mudo e só com imagem. O som é o do próprio clipe, que o tocador
 * normal (o do serviço) toca no lugar do áudio da música; assim imagem e som são do mesmo vídeo e andam juntos.
 */
@OptIn(UnstableApi::class)
class ReprodutorClipe(ctx: Context, private val videoId: String, private val mp4: Boolean) {
    val player: ExoPlayer = ExoPlayer.Builder(ctx.applicationContext)
        // Guarda pouco à frente (2 a 15 s): o clipe gasta menos dados e some da memória ao fechar.
        .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(2_000, 15_000, 1_000, 1_500).build())
        .build().apply {
            volume = 0f
            playWhenReady = false
            trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
        }

    /** O ponto do clipe, em ms, que está na posição 0 do [player]. */
    private var inicioMs = 0L
    private var abertoEm = 0L
    private var travadoDesde = 0L
    private val _sincronizado = MutableStateFlow(false)
    val sincronizado: StateFlow<Boolean> = _sincronizado.asStateFlow()
    private val fabrica = ProgressiveMediaSource.Factory(FonteSabrVideo.Fabrica(), ExtratoresDoClipe)

    /** Abre o vídeo para começar em [aPartirDeMs]; fica parado no primeiro quadro até o áudio chegar lá. */
    fun abrir(aPartirDeMs: Long) {
        inicioMs = aPartirDeMs.coerceAtLeast(0)
        abertoEm = SystemClock.elapsedRealtime()
        travadoDesde = 0
        _sincronizado.value = false
        player.playWhenReady = false
        player.setMediaSource(fabrica.createMediaSource(MediaItem.fromUri(FonteSabrVideo.uri(videoId, inicioMs, mp4))))
        player.prepare()
    }

    /**
     * Põe o vídeo no ritmo do áudio (que é o relógio de verdade): toca e pausa junto, acelera ou desacelera um pouco
     * para fechar uma diferença pequena e, se ela passar de 1,5 s (o áudio foi para outro ponto), abre de novo.
     */
    fun ajustar(audioMs: Long, tocando: Boolean, velocidade: Float) {
        RelogioDoClipe.posicaoMs = audioMs
        val agora = SystemClock.elapsedRealtime()
        if (player.playbackState == Player.STATE_IDLE) return
        val espera = inicioMs - audioMs
        if (espera > 3_000) {
            // O áudio voltou para antes do ponto de entrada: abre de novo mais perto.
            if (agora - abertoEm > 1_500) abrir(audioMs + if (tocando) 1_200 else 0)
            return
        }
        if (espera > 0) { player.playWhenReady = false; return } // ainda não chegou ao ponto de entrada
        if (!tocando) { player.playWhenReady = false; return }
        player.playWhenReady = true
        if (player.playbackState == Player.STATE_BUFFERING) {
            if (travadoDesde == 0L) travadoDesde = agora
            if (agora - travadoDesde > 8_000) abrir(audioMs + 1_200)
            return
        }
        travadoDesde = 0
        if (player.playbackState != Player.STATE_READY) return
        val atrasoMs = audioMs - (inicioMs + player.currentPosition) // positivo: o vídeo está atrasado
        if (abs(atrasoMs) < 500) _sincronizado.value = true
        when {
            abs(atrasoMs) > 1_500 && agora - abertoEm > 4_000 -> abrir(audioMs + 1_200)
            abs(atrasoMs) > 120 -> player.setPlaybackSpeed(velocidade * (1f + (atrasoMs / 4_000f).coerceIn(-.15f, .15f)))
            else -> player.setPlaybackSpeed(velocidade)
        }
    }

    fun liberar() {
        player.release()
    }
}
