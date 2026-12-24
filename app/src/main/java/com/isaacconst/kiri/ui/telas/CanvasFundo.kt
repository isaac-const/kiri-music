package com.isaacconst.kiri.ui.telas

import kotlin.math.abs
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.tocador.Canvas
import com.isaacconst.kiri.tocador.TrechoCanvas
import kotlinx.coroutines.delay

/** Há um vídeo no fundo do player: os ícones da barra de status precisam ser claros. Lido por quem cuida das barras. */
internal val canvasNaTela = mutableStateOf(false)

/** O trecho de clipe de [m] para o fundo do player, ou null enquanto não há um. */
@Composable
internal fun trechoDoCanvas(m: Musica, ligado: Boolean): TrechoCanvas? {
    val ctx = LocalContext.current
    val trecho by produceState<Pair<String, TrechoCanvas>?>(null, m.id, ligado) {
        value = null
        if (!ligado) return@produceState
        // Quem está pulando músicas não precisa baixar o clipe de cada uma.
        delay(700)
        val rede = ctx.getSystemService(android.net.ConnectivityManager::class.java)
        val semCobranca = rede?.getNetworkCapabilities(rede.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ?: true
        Canvas.preparar(ctx, m, if (semCobranca) 720 else 480)?.let { value = m.id to it }
    }
    return trecho?.takeIf { ligado && it.first == m.id }?.second
}

/**
 * O trecho preenchendo a tela inteira (cortado nas laterais, como um vídeo vertical), com um véu escuro para os
 * controles continuarem legíveis. [aoAparecer] avisa quando há imagem, para o player trocar para o visual escuro.
 */
@Composable
internal fun CanvasDoFundo(trecho: TrechoCanvas, tocando: Boolean, aoAparecer: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val player = remember(trecho) { Canvas.player(ctx, trecho) }
    var forma by remember(player) { mutableFloatStateOf(16f / 9f) }
    var quadro by remember(player) { mutableStateOf(false) }
    DisposableEffect(player) {
        val ouvinte = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) forma = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            }
            override fun onRenderedFirstFrame() { quadro = true; aoAparecer(true) }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                android.util.Log.w("KiriCanvas", "O trecho não tocou: ${error.errorCodeName}", error)
                aoAparecer(false)
                trecho.arquivo.delete()
            }
        }
        player.addListener(ouvinte)
        onDispose { player.removeListener(ouvinte); aoAparecer(false); player.release() }
    }
    // Fora da tela (outro app, tela apagada) o vídeo para, para não gastar bateria.
    var visivel by remember { mutableStateOf(true) }
    LifecycleStartEffect(player) { visivel = true; onStopOrDispose { visivel = false } }
    LaunchedEffect(player, tocando, visivel) { player.playWhenReady = tocando && visivel }
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val largura = maxWidth
        val altura = maxHeight
        // Cobre a tela toda mantendo a proporção do vídeo.
        val (w, h) = if (largura / altura < forma) altura * forma to altura else largura to largura / forma
        // Uma deriva lenta para os lados: dá vida a clipes que são quase uma imagem parada e mostra mais do quadro largo.
        val deriva = remember(player) { Animatable(0f) }
        LaunchedEffect(player, tocando, visivel) {
            if (!tocando || !visivel) return@LaunchedEffect
            var alvo = if (deriva.targetValue > 0f) -1f else 1f
            while (true) {
                deriva.animateTo(alvo, tween((abs(alvo - deriva.value) * 9_000).toInt(), easing = FastOutSlowInEasing))
                alvo = -alvo
            }
        }
        val folga = with(LocalDensity.current) { ((w - largura) / 2).toPx().coerceAtLeast(0f) }
        AndroidView(
            factory = { TextureView(it).also { v -> v.isOpaque = false; player.setVideoTextureView(v) } },
            onRelease = { player.clearVideoTextureView(it) },
            modifier = Modifier.requiredSize(w, h).graphicsLayer { translationX = deriva.value * minOf(folga, size.width * .12f) },
        )
        if (quadro) Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .7f), .12f to Color.Black.copy(alpha = .58f), .2f to Color.Black.copy(alpha = .15f),
                    .48f to Color.Black.copy(alpha = .3f), .62f to Color.Black.copy(alpha = .66f), .72f to Color.Black.copy(alpha = .8f), 1f to Color.Black.copy(alpha = .9f),
                ),
            ),
        )
    }
}
