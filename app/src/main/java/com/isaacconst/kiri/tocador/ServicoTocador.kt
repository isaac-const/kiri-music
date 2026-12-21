package com.isaacconst.kiri.tocador

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.isaacconst.kiri.MainActivity
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.Qualidade
import com.isaacconst.kiri.dados.RepositorioAjustes
import com.metrolist.innertubex.extraction.AudioQuality
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Toca em segundo plano. A sessão de mídia cria sozinha a notificação e os controles da tela
 * de bloqueio, do fone Bluetooth e do relógio. Aqui também ficam o cache de áudio, o equalizador,
 * a velocidade, o timer de dormir e o coração da notificação.
 */
@OptIn(UnstableApi::class)
class ServicoTocador : MediaSessionService() {
    private companion object {
        val CURTIR = SessionCommand("kiri.curtir", Bundle.EMPTY)
    }

    private var sessao: MediaSession? = null
    private val escopo = MainScope()
    private var ajustes = Ajustes()
    /** Abaixa o volume no último minuto do timer. */
    private var fatorTimer = 1f
    private var errosSeguidos = 0

    /** Abaixa as músicas gravadas mais altas para todas soarem parecido (nunca aumenta, para não distorcer). */
    private fun aplicarVolume(p: Player) {
        val db = p.currentMediaItem?.mediaId?.let { Extrator.volumes[it] ?: CacheAudio.volume(it) }
        val base = if (ajustes.normalizarVolume && db != null && db > 0) Math.pow(10.0, -db / 20).toFloat().coerceIn(0.2f, 1f) else 1f
        p.volume = base * fatorTimer
    }

    private fun botaoCurtir(p: Player): CommandButton {
        val curtida = p.currentMediaItem?.mediaId in Ponte.curtidas.value
        return CommandButton.Builder(if (curtida) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
            .setDisplayName(if (curtida) "Descurtir" else "Curtir")
            .setSessionCommand(CURTIR)
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build()
    }

    private fun atualizarBotoes() {
        val s = sessao ?: return
        s.setMediaButtonPreferences(listOf(botaoCurtir(s.player)))
    }

    private fun aplicarEq(p: ExoPlayer) {
        Ponte.sessaoAudio.value = p.audioSessionId
        val info = Equalizador.prender(p.audioSessionId)
        Ponte.eq.value = info
        if (info == null) return
        val salvas = ajustes.eqBandas.split(',').mapNotNull { it.trim().toIntOrNull() }
        val bandas = if (salvas.size == info.frequenciasHz.size) salvas
        else Equalizador.ganhos(ajustes.eqPredefinicao, info.frequenciasHz, info.minMb, info.maxMb)
        Equalizador.aplicar(ajustes.eqLigado, bandas, ajustes.eqGrave)
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            // Arquivos (content:// e file://) pelo DefaultDataSource; o resto (kiri-yt://) passa pelo cache e pela FonteYt.
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(this, CacheAudio.fabrica(this))))
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        val abrirApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        sessao = MediaSession.Builder(this, player)
            .setSessionActivity(abrirApp)
            .setMediaButtonPreferences(listOf(botaoCurtir(player)))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
                    MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(CURTIR).build())
                        .build()

                override fun onCustomCommand(
                    session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle,
                ): ListenableFuture<SessionResult> {
                    if (customCommand.customAction == CURTIR.customAction) {
                        session.player.currentMediaItem?.mediaId?.let { Ponte.curtir.tryEmit(it) }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()
        player.addListener(object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_PLAYBACK_STATE_CHANGED)) aplicarVolume(p)
                if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) atualizarBotoes()
                if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) && p.playbackState == Player.STATE_READY) errosSeguidos = 0
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                // Timer "fim da música": o tocador pausou no fim, então o timer acabou.
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) Ponte.timer.value = null
            }

            override fun onPlayerError(error: PlaybackException) {
                // Pula a música que falhou, mas para depois de 3 seguidas (provavelmente sem internet).
                if (!ajustes.pularErro || ++errosSeguidos > 3 || !player.hasNextMediaItem()) return
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        })
        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onAudioSessionIdChanged(eventTime: AnalyticsListener.EventTime, audioSessionId: Int) = aplicarEq(player)
        })
        // Os ajustes de Reprodução valem aqui, no próprio tocador.
        escopo.launch {
            RepositorioAjustes(this@ServicoTocador).ajustes.collect { a ->
                ajustes = a
                player.skipSilenceEnabled = a.pularSilencio
                player.playbackParameters = PlaybackParameters(a.velocidade.coerceIn(0.5f, 2f), a.tom.coerceIn(0.5f, 2f))
                aplicarVolume(player)
                aplicarEq(player)
                Extrator.qualidade = if (a.qualidade == Qualidade.Alta) AudioQuality.HIGH else AudioQuality.LOW
                CacheAudio.limiteMb = a.limiteCacheMb
            }
        }
        escopo.launch { Ponte.curtidas.collect { atualizarBotoes() } }
        escopo.launch {
            Ponte.timer.collectLatest { t ->
                fatorTimer = 1f
                aplicarVolume(player)
                player.pauseAtEndOfMediaItems = t?.fimDaMusica == true
                val fim = t?.fimMs ?: return@collectLatest
                while (true) {
                    val resta = fim - System.currentTimeMillis()
                    if (resta <= 0) {
                        player.pause()
                        Ponte.timer.value = null
                        break
                    }
                    if (ajustes.timerSuave && resta < 60_000) {
                        fatorTimer = (resta / 60_000f).coerceIn(0.05f, 1f)
                        aplicarVolume(player)
                    }
                    delay(500)
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = sessao

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = sessao?.player
        if (p != null && ajustes.pararAoFechar) p.pause()
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        escopo.cancel()
        Equalizador.soltar()
        sessao?.run {
            player.release()
            release()
        }
        sessao = null
        super.onDestroy()
    }
}
