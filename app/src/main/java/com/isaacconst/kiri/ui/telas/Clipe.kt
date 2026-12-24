package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import android.content.pm.ActivityInfo
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.isaacconst.kiri.EstadoTocador
import com.isaacconst.kiri.dados.FormatoCapa
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.tocador.EstadoClipe
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.forma
import com.isaacconst.kiri.ui.tempo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/**
 * A capa do player, que é um cartão de dois lados: tocar nela vira o cartão e procura o clipe; o outro lado é o vídeo.
 * Tocar de novo desvira. Em tela cheia o vídeo sai daqui, porque ele só pode ser desenhado num lugar por vez.
 */
@Composable
internal fun CartaoDaCapa(
    m: Musica, formato: FormatoCapa, clipe: EstadoClipe, temClipe: Boolean, tocando: Boolean, emTelaCheia: Boolean,
    aoVirar: () -> Unit, aoAmpliar: () -> Unit,
    /** O canvas está no fundo: a capa sai da frente, mas o toque continua virando para o clipe. */
    semCapa: Boolean = false,
) {
    val ligado = (clipe as? EstadoClipe.Ligado)?.takeIf { it.musicaId == m.id }
    val procurando = clipe is EstadoClipe.Procurando && clipe.musicaId == m.id
    val giro by animateFloatAsState(if (ligado != null || procurando) 180f else 0f, tween(420, easing = FastOutSlowInEasing), label = "giro")
    val proporcao by animateFloatAsState(if (ligado != null) 16f / 9f else 1f, tween(300), label = "proporcao")
    Box(Modifier.fillMaxSize().padding(horizontal = if (ligado != null) 16.dp else 32.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        // Sem fillMaxWidth: faltando altura, a capa encolhe em vez de passar por cima do nome da música e do topo.
        Box(
            Modifier.widthIn(max = if (ligado != null) 520.dp else 360.dp).aspectRatio(proporcao).graphicsLayer {
                // Passando da metade, o lado de trás entra já desvirado, para não aparecer espelhado.
                rotationY = if (giro <= 90f) giro else giro - 180f
                cameraDistance = 16f * density
            },
        ) {
            if (giro <= 90f) {
                val forma: Shape = formato.forma()
                Box(Modifier.fillMaxSize().clip(forma).then(if (temClipe) Modifier.clickable(onClickLabel = tr("Ver o clipe"), onClick = aoVirar) else Modifier)) {
                    if (!semCapa) Capa(m, Modifier.fillMaxSize(), forma)
                }
            } else {
                val verso = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Color.Black)
                // O vídeo só entra com o cartão parado: a superfície dele não gira junto com o resto.
                if (ligado != null && giro == 180f && !emTelaCheia) Box(verso) {
                    VideoDoClipe(ligado.player, ligado.sincronizado, tocando, Modifier.fillMaxSize())
                    // O vídeo é uma view de verdade, que engole o toque; esta camada transparente deixa o toque chegar ao app.
                    Box(Modifier.fillMaxSize().clickable(onClickLabel = tr("Voltar para a capa"), onClick = aoVirar))
                    BotaoDoVideo(Icons.Rounded.Fullscreen, tr("Tela cheia"), aoAmpliar, Modifier.align(Alignment.BottomEnd).padding(8.dp))
                } else Box(verso.clickable(onClickLabel = tr("Voltar para a capa"), onClick = aoVirar), contentAlignment = Alignment.Center) {
                    if (procurando) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp, color = Color.White)
                        Text(tr("Procurando o clipe"), color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BotaoDoVideo(icone: ImageVector, descricao: String, aoClicar: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = aoClicar, shape = CircleShape, color = Color.Black.copy(alpha = .6f), contentColor = Color.White, modifier = modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icone, descricao, Modifier.size(24.dp)) }
    }
}

private fun proporcaoDe(v: VideoSize) = if (v.width > 0 && v.height > 0) v.width * v.pixelWidthHeightRatio / v.height else 16f / 9f

/** O vídeo do clipe, inteiro dentro do espaço dado, no formato do próprio vídeo. */
@Composable
private fun VideoDoClipe(player: ExoPlayer, sincronizado: StateFlow<Boolean>, tocando: Boolean, modifier: Modifier) {
    var forma by remember(player) { mutableFloatStateOf(proporcaoDe(player.videoSize)) }
    var quadro by remember(player) { mutableStateOf(false) }
    val sincronizou by sincronizado.collectAsState()
    // Com a música tocando, o vídeo só aparece quando alcança o áudio; parada, mostra o primeiro quadro assim que ele existir.
    val mostrar = quadro && (sincronizou || !tocando)
    DisposableEffect(player) {
        val ouvinte = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) { forma = proporcaoDe(videoSize) }
            override fun onRenderedFirstFrame() { quadro = true }
        }
        player.addListener(ouvinte)
        onDispose { player.removeListener(ouvinte) }
    }
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx -> SurfaceView(ctx).also { player.setVideoSurfaceView(it) } },
            update = { it.keepScreenOn = tocando },
            onRelease = { player.clearVideoSurfaceView(it) },
            modifier = Modifier.aspectRatio(forma.coerceIn(.3f, 4f)),
        )
        if (!mostrar) Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp, color = Color.White)
        }
    }
}

/** O clipe na tela toda, deitada quando o vídeo é largo, sem as barras do sistema. Um toque mostra os controles. */
@Composable
internal fun ClipeTelaCheia(clipe: EstadoClipe.Ligado, estado: EstadoTocador, aoTocarPausar: () -> Unit, aoBuscar: (Float) -> Unit, aoSair: () -> Unit) {
    val atividade = LocalActivity.current
    val view = LocalView.current
    // Um campo de texto com foco por trás do player manteria o teclado aberto sobre o vídeo.
    val teclado = LocalSoftwareKeyboardController.current
    val foco = LocalFocusManager.current
    LaunchedEffect(Unit) { foco.clearFocus(); teclado?.hide() }
    DisposableEffect(atividade) {
        val barras = atividade?.let { WindowCompat.getInsetsController(it.window, view) }
        barras?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        barras?.hide(WindowInsetsCompat.Type.systemBars())
        if (proporcaoDe(clipe.player.videoSize) > 1f) atividade?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            // Ao girar, a tela é recriada e continua cheia; só devolve tudo quando se sai de verdade.
            if (atividade?.isChangingConfigurations != true) {
                barras?.show(WindowInsetsCompat.Type.systemBars())
                atividade?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
    BackHandler(onBack = aoSair)
    var controles by remember { mutableStateOf(true) }
    var arrastando by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(controles, estado.tocando, arrastando) {
        if (controles && estado.tocando && arrastando == null) { delay(3_000); controles = false }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VideoDoClipe(clipe.player, clipe.sincronizado, estado.tocando, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = tr("Mostrar controles")) { controles = !controles })
        if (controles) Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(16.dp)) {
            BotaoDoVideo(Icons.Rounded.FullscreenExit, tr("Sair da tela cheia"), aoSair, Modifier.align(Alignment.TopEnd))
            Surface(onClick = aoTocarPausar, shape = CircleShape, color = Color.Black.copy(alpha = .6f), contentColor = Color.White, modifier = Modifier.align(Alignment.Center).size(72.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (estado.tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (estado.tocando) tr("Pausar") else tr("Tocar"), Modifier.size(40.dp))
                }
            }
            val duracao = estado.atual?.duracaoMs ?: 0L
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = .6f), CircleShape).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(tempo(estado.posicaoMs), color = Color.White, fontSize = 13.sp)
                Slider(
                    value = arrastando ?: estado.progresso.coerceIn(0f, 1f), onValueChange = { arrastando = it },
                    onValueChangeFinished = { arrastando?.let(aoBuscar); arrastando = null },
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = .4f)),
                )
                Text(tempo(duracao), color = Color.White, fontSize = 13.sp)
            }
        }
    }
}
