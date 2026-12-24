package com.isaacconst.kiri.tocador

import com.isaacconst.kiri.idioma.tr
import android.app.PendingIntent
import android.content.Intent
import android.widget.Toast
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.SettableFuture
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
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.yt.Yt

/**
 * Toca em segundo plano. A sessão de mídia cria sozinha a notificação e os controles da tela
 * de bloqueio, do fone Bluetooth e do relógio. Aqui também ficam o cache de áudio, o equalizador,
 * a velocidade, o timer de dormir e o coração da notificação. Como serviço de biblioteca, também
 * deixa o Android Auto, o Assistente e o Bluetooth do carro navegarem e tocarem.
 */
@OptIn(UnstableApi::class)
class ServicoTocador : MediaLibraryService() {
    private companion object {
        val CURTIR = SessionCommand("kiri.curtir", Bundle.EMPTY)

        /** Quem pode navegar pela biblioteca: o app, o carro, o Assistente, o Bluetooth e a interface do Android. */
        val CONFIAVEIS = setOf(
            "com.google.android.projection.gearhead", "com.google.android.googlequicksearchbox", "com.google.android.carassistant",
            "com.android.bluetooth", "com.android.systemui", "android",
        )
    }

    private var sessao: MediaLibrarySession? = null
    private lateinit var player: ExoPlayer
    private var ouvinte: Player.Listener? = null
    private var analitico: AnalyticsListener? = null
    private val escopo = MainScope()
    private var ajustes = Ajustes()
    /** Abaixa o volume no último minuto do timer. */
    private var fatorTimer = 1f
    private var errosSeguidos = 0
    private var mistura: Mistura? = null

    /** Abaixa as músicas gravadas mais altas para todas soarem parecido (nunca aumenta, para não distorcer). */
    private fun volumeBase(id: String?): Float {
        val db = id?.let { Extrator.volumes[it] ?: CacheAudio.volume(it) }
        return if (ajustes.normalizarVolume && db != null && db > 0) Math.pow(10.0, -db / 20).toFloat().coerceIn(0.2f, 1f) else 1f
    }

    private fun aplicarVolume(p: Player) {
        // Durante o crossfade o volume é controlado pela mistura.
        if (mistura?.misturando == true) return
        p.volume = volumeBase(p.currentMediaItem?.mediaId) * fatorTimer
    }

    private fun botaoCurtir(p: Player): CommandButton {
        val curtida = p.currentMediaItem?.mediaId in Ponte.curtidas.value
        return CommandButton.Builder(if (curtida) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
            .setDisplayName(if (curtida) tr("Descurtir") else tr("Curtir"))
            .setSessionCommand(CURTIR)
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build()
    }

    private fun atualizarBotoes() {
        val s = sessao ?: return
        s.setMediaButtonPreferences(listOf(botaoCurtir(s.player)))
    }

    /** Passa a música e o estado de reprodução para o widget da tela inicial. */
    private fun atualizarWidget() {
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        val tocando = player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED
        WidgetTocador.atualizar(
            this, escopo,
            EstadoWidget(
                item != null, (meta?.displayTitle ?: meta?.title)?.toString().orEmpty(), meta?.artist?.toString().orEmpty(), meta?.artworkUri?.toString(), tocando,
                curtida = item?.mediaId?.removePrefix(com.isaacconst.kiri.jukebox.Jukebox.PREFIXO_ID) in Ponte.curtidas.value,
                curtivel = Ponte.curtir.subscriptionCount.value > 0,
            ),
        )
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

    private val atributos = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build()

    /** Um tocador igual ao principal. [foco]: só um tocador por vez cuida do foco de áudio. */
    private fun criarTocador(foco: Boolean): ExoPlayer = ExoPlayer.Builder(this)
        // Arquivos (content:// e file://) pelo DefaultDataSource; kiri-jukebox:// pelo Jukebox; o resto (kiri-yt://) passa pelo cache e pela FonteYt.
        .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(this, com.isaacconst.kiri.jukebox.RoteadorFonte(CacheAudio.fabrica(this)))))
        .setAudioAttributes(atributos, foco)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    private fun configurar(p: ExoPlayer) {
        p.skipSilenceEnabled = ajustes.pularSilencio
        p.playbackParameters = PlaybackParameters(ajustes.velocidade.coerceIn(0.5f, 2f), ajustes.tom.coerceIn(0.5f, 2f))
    }

    /** Crossfade: o tocador novo passa a ser o da sessão; devolve o antigo, que a mistura solta no fim. */
    private fun trocarTocador(novo: ExoPlayer): ExoPlayer {
        val velho = player
        ouvinte?.let { velho.removeListener(it); novo.addListener(it) }
        analitico?.let { velho.removeAnalyticsListener(it); novo.addAnalyticsListener(it) }
        player = novo
        sessao?.setPlayer(novo)
        aplicarEq(novo)
        atualizarBotoes()
        atualizarWidget()
        return velho
    }

    override fun onCreate() {
        super.onCreate()
        Ponte.servicoAtivo = true
        // Pausado, o serviço sai logo do primeiro plano e a notificação pode ser dispensada (o padrão são
        // 10 minutos). A folga cobre os instantes em que o tocador para entre uma música e outra.
        setForegroundServiceTimeoutMs(3_000)
        player = criarTocador(foco = true)
        mistura = Mistura(
            principal = { player }, criarTocador = { criarTocador(foco = false).also(::configurar) },
            trocar = ::trocarTocador, devolverFoco = { it.setAudioAttributes(atributos, true) },
            escopo = escopo, volumeBase = ::volumeBase, fatorTimer = { fatorTimer },
        ).also { it.iniciar() }
        val abrirApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        sessao = MediaLibrarySession.Builder(this, player, object : MediaLibrarySession.Callback {
            override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
                MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon().add(CURTIR).build())
                    .build()

            override fun onCustomCommand(
                session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle,
            ): ListenableFuture<SessionResult> {
                if (customCommand.customAction == CURTIR.customAction) {
                    session.player.currentMediaItem?.mediaId?.let { Ponte.curtir.tryEmit(it) }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            // ---- Navegação e pedidos do carro ----

            private fun confiavel(c: MediaSession.ControllerInfo) = (c.packageName == packageName || c.isTrusted || c.packageName in CONFIAVEIS)

            override fun onGetLibraryRoot(
                session: MediaLibrarySession, browser: MediaSession.ControllerInfo, params: MediaLibraryService.LibraryParams?,
            ): ListenableFuture<LibraryResult<MediaItem>> =
                // A biblioteca tem o histórico e as músicas da conta: só quem é do carro ou do sistema entra.
                if (!confiavel(browser)) Futures.immediateFuture(LibraryResult.ofError(LibraryResult.RESULT_ERROR_PERMISSION_DENIED))
                else Futures.immediateFuture(LibraryResult.ofItem(ArvoreMidia.raiz(), params))

            override fun onGetChildren(
                session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, page: Int, pageSize: Int,
                params: MediaLibraryService.LibraryParams?,
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                if (!confiavel(browser)) return Futures.immediateFuture(LibraryResult.ofError(LibraryResult.RESULT_ERROR_PERMISSION_DENIED))
                return noEscopo {
                    val itens = ArvoreMidia.filhos(this@ServicoTocador, parentId)
                    if (itens == null) LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
                    else LibraryResult.ofItemList(ImmutableList.copyOf(itens.drop(page * pageSize).take(pageSize)), params)
                }
            }

            override fun onGetItem(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String): ListenableFuture<LibraryResult<MediaItem>> {
                if (!confiavel(browser)) return Futures.immediateFuture(LibraryResult.ofError(LibraryResult.RESULT_ERROR_PERMISSION_DENIED))
                return noEscopo {
                    Armazem.iniciar(this@ServicoTocador)
                    ArvoreMidia.item(mediaId)?.let { LibraryResult.ofItem(it, null) } ?: LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
                }
            }

            /** O carro manda só o id da música: aqui ele vira o endereço de onde tocar. */
            override fun onAddMediaItems(
                mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>,
            ): ListenableFuture<MutableList<MediaItem>> = noEscopo {
                Armazem.iniciar(this@ServicoTocador)
                mediaItems.map { resolver(it) }.toMutableList()
            }

            /** Tocar uma música da lista do carro enfileira o resto da lista, como no app. */
            override fun onSetMediaItems(
                mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long,
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = noEscopo {
                Armazem.iniciar(this@ServicoTocador)
                val unico = mediaItems.singleOrNull()
                val lista = if (unico != null && unico.localConfiguration == null) ArvoreMidia.listaDe(unico.mediaId) else null
                val i = lista?.indexOfFirst { it.id == unico?.mediaId } ?: -1
                if (lista != null && i >= 0) MediaSession.MediaItemsWithStartPosition(lista.map { it.paraItem() }, i, startPositionMs)
                else MediaSession.MediaItemsWithStartPosition(mediaItems.map { resolver(it) }, startIndex, startPositionMs)
            }
        })
            .setSessionActivity(abrirApp)
            .setBitmapLoader(CapaDaNotificacao(this))
            .setMediaButtonPreferences(listOf(botaoCurtir(player)))
            .build()
        val ouvinteNovo = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) { mistura?.aoMudarMusica(reason) }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT || reason == Player.DISCONTINUITY_REASON_SKIP) mistura?.aoBuscar()
            }

            override fun onEvents(p: Player, events: Player.Events) {
                if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_PLAYBACK_STATE_CHANGED)) aplicarVolume(p)
                if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) atualizarBotoes()
                if (events.containsAny(
                        Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED,
                        Player.EVENT_MEDIA_METADATA_CHANGED, Player.EVENT_TIMELINE_CHANGED,
                    )
                ) atualizarWidget()
                if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) && p.playbackState == Player.STATE_READY) errosSeguidos = 0
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                mistura?.aoPausar(playWhenReady)
                // Timer "fim da música": o tocador pausou no fim, então o timer acabou.
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) Ponte.timer.value = null
            }

            override fun onPlayerError(error: PlaybackException) {
                mistura?.cancelar(tr("erro no tocador"))
                avisarFalha(player.currentMediaItem?.mediaMetadata?.run { displayTitle ?: title }, error)
                // Pula a música que falhou, mas para depois de 3 seguidas (provavelmente sem internet).
                if (!ajustes.pularErro || ++errosSeguidos > 3 || !player.hasNextMediaItem()) return
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        }
        ouvinte = ouvinteNovo
        player.addListener(ouvinteNovo)
        val analiticoNovo = object : AnalyticsListener {
            override fun onAudioSessionIdChanged(eventTime: AnalyticsListener.EventTime, audioSessionId: Int) = aplicarEq(player)
        }
        analitico = analiticoNovo
        player.addAnalyticsListener(analiticoNovo)
        // Os ajustes de Reprodução valem aqui, no próprio tocador.
        escopo.launch {
            RepositorioAjustes(this@ServicoTocador).ajustes.collect { a ->
                ajustes = a
                // O idioma vale também para o widget.
                atualizarWidget()
                configurar(player)
                aplicarVolume(player)
                aplicarEq(player)
                Extrator.qualidade = if (a.qualidade == Qualidade.Alta) AudioQuality.HIGH else AudioQuality.LOW
                CacheAudio.limiteMb = a.limiteCacheMb
                mistura?.duracaoMs = a.crossfadeSegundos * 1_000L
                mistura?.ligada = a.crossfade
            }
        }
        escopo.launch { Ponte.curtidas.collect { atualizarBotoes(); atualizarWidget() } }
        escopo.launch { Ponte.curtir.subscriptionCount.collect { atualizarWidget() } }
        // O Jukebox gera o áudio aos poucos e precisa saber até onde o tocador já chegou.
        escopo.launch {
            while (true) {
                if (player.currentMediaItem?.mediaId?.startsWith(com.isaacconst.kiri.jukebox.Jukebox.PREFIXO_ID) == true) com.isaacconst.kiri.jukebox.Jukebox.posicaoMs = player.currentPosition
                delay(80)
            }
        }
        // Botões do widget da tela inicial.
        escopo.launch {
            Ponte.comandoWidget.collect { acao ->
                when (acao) {
                    WidgetTocador.ANTERIOR -> player.seekToPrevious()
                    WidgetTocador.PROXIMA -> player.seekToNext()
                    WidgetTocador.REDESENHAR -> atualizarWidget()
                    WidgetTocador.CURTIR -> player.currentMediaItem?.mediaId?.let { Ponte.curtir.tryEmit(it) }
                    WidgetTocador.TOCAR_PAUSAR -> if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) player.pause() else {
                        if (player.playbackState == Player.STATE_IDLE) player.prepare()
                        player.play()
                    }
                }
            }
        }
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

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = sessao

    /** Faz o trabalho no escopo do serviço e entrega o resultado como [ListenableFuture], que é o que a sessão espera. */
    private fun <T> noEscopo(bloco: suspend () -> T): ListenableFuture<T> {
        val f = SettableFuture.create<T>()
        escopo.launch { runCatching { bloco() }.onSuccess { f.set(it) }.onFailure { f.setException(it) } }
        return f
    }

    /** Item vindo de fora só com o id (carro, Assistente): acha a música e põe o endereço de onde tocar. */
    /** Diz por que a música foi pulada: sem isso ela só passa para a próxima, em silêncio. */
    private fun avisarFalha(titulo: CharSequence?, erro: PlaybackException) {
        val raiz = generateSequence<Throwable>(erro) { it.cause }.last()
        val motivo = if (raiz is java.net.UnknownHostException) tr("sem conexão")
        else raiz.message?.lineSequence()?.firstOrNull()?.take(80)?.takeIf { it.isNotBlank() } ?: erro.errorCodeName
        val nome = titulo?.toString()?.let { if (it.length > 30) it.take(29) + "…" else it } ?: tr("a música")
        Toast.makeText(this, tr("Não deu para tocar {0}: {1}", nome, motivo), Toast.LENGTH_LONG).show()
    }

    private fun resolver(item: MediaItem): MediaItem {
        if (item.localConfiguration != null) return item
        ArvoreMidia.achar(item.mediaId)?.let { return it.paraItem() }
        // Um id de vídeo do YouTube que o app não conhece ainda também toca.
        if (Regex("[A-Za-z0-9_-]{11}").matches(item.mediaId)) return item.buildUpon().setUri(FonteYt.uri(item.mediaId)).build()
        return item
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = sessao?.player
        if (p != null && ajustes.pararAoFechar) p.pause()
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        Ponte.servicoAtivo = false
        WidgetTocador.limpar(this)
        mistura?.soltar()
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
