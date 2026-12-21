package com.isaacconst.kiri.ui.telas

import androidx.compose.foundation.basicMarquee
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.EstadoTocador
import android.text.format.DateFormat
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.ui.NomeDoArtista
import com.isaacconst.kiri.ui.DialogoNovaPlaylist
import java.util.Date
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import com.isaacconst.kiri.Repetir
import com.isaacconst.kiri.dados.FormatoCapa
import com.isaacconst.kiri.yt.EstatVideo
import android.view.SurfaceView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Image
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.isaacconst.kiri.tocador.EstadoClipe
import com.isaacconst.kiri.jukebox.Jukebox
import com.isaacconst.kiri.ui.BarraOndulada
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.forma
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import com.isaacconst.kiri.dados.ModoFila
import kotlinx.coroutines.launch
import com.isaacconst.kiri.ui.tempo

class AcoesPlayer(
    val fechar: () -> Unit,
    val tocarPausar: () -> Unit,
    val proxima: () -> Unit,
    val anterior: () -> Unit,
    val buscar: (Float) -> Unit,
    val aleatorio: () -> Unit,
    val repetir: () -> Unit,
    val curtir: (String) -> Unit,
    val abrirLetra: () -> Unit,
    val irPara: (Int) -> Unit,
    val timer: (Int?) -> Unit,
    val mais: () -> Unit = {},
    val removerDaFila: (Int) -> Unit = {},
    val limparProximas: () -> Unit = {},
    val moverNaFila: (Int, Int) -> Unit = { _, _ -> },
    val salvarFila: (String, Boolean) -> Unit = { _, _ -> },
    val timerFimDaMusica: () -> Unit = {},
    val mudarSom: (velocidade: Float, tom: Float) -> Unit = { _, _ -> },
    val abrirEqualizador: () -> Unit = {},
    val mudarModoFila: (ModoFila) -> Unit = {},
    val verArtista: (Musica) -> Unit = {},
    val alternarClipe: () -> Unit = {},
)

/** Fundo do player: um leve tom do container primário no topo, que some para a cor de fundo. */
@Composable
fun fundoTingido(): Brush {
    val c = MaterialTheme.colorScheme
    return Brush.verticalGradient(0f to c.primaryContainer.copy(alpha = .55f).compositeOver(c.surface), 0.58f to c.surface)
}

/** Botão do grupo de controles: muda a curvatura quando é apertado, como pede o Material 3 Expressive. */
@Composable
private fun BotaoGrupo(
    icone: ImageVector, descricao: String, largura: Dp, altura: Dp, raio: Dp, fundo: Color, cor: Color, tamanhoIcone: Dp, aoClicar: () -> Unit,
) {
    val toque = remember { MutableInteractionSource() }
    val apertado by toque.collectIsPressedAsState()
    val r by animateDpAsState(if (apertado) raio / 2 else raio, label = "raio")
    Surface(onClick = aoClicar, interactionSource = toque, shape = RoundedCornerShape(r), color = fundo, contentColor = cor, modifier = Modifier.size(largura, altura)) {
        Box(contentAlignment = Alignment.Center) {
            // O ícone novo cresce com mola e o antigo encolhe rápido (play vira pausa sem esmaecer).
            AnimatedContent(
                icone, label = "icone",
                transitionSpec = { (scaleIn(spring(dampingRatio = .6f, stiffness = 600f), .5f)) togetherWith scaleOut(tween(90), .5f) },
            ) { Icon(it, descricao, Modifier.size(tamanhoIcone)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaPlayer(estado: EstadoTocador, curtida: Boolean, formato: FormatoCapa, velocidade: Float, tom: Float, modoFila: ModoFila, estatisticas: Map<String, EstatVideo>, clipe: EstadoClipe, acoes: AcoesPlayer) {
    val musica = estado.atual ?: return
    val c = MaterialTheme.colorScheme
    var timer by remember { mutableStateOf(false) }
    var som by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()
    // Arrastar para cima abre a fila acompanhando o dedo; arrastar para baixo fecha o player.
    var filaP by remember { mutableFloatStateOf(0f) }
    var descida by remember { mutableFloatStateOf(0f) }
    var abertaAntes by remember { mutableStateOf(false) }
    val pulo = remember { Animatable(1f) }
    var primeira by remember { mutableStateOf(true) }
    var indiceAntes by remember { mutableIntStateOf(estado.indice) }
    LaunchedEffect(curtida) {
        if (primeira) { primeira = false; return@LaunchedEffect }
        if (curtida) { pulo.snapTo(.6f); pulo.animateTo(1f, spring(dampingRatio = .35f, stiffness = 420f)) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(fundoTingido())) {
        val alturaPx = with(LocalDensity.current) { maxHeight.toPx() }
        val painelPx = alturaPx * .88f
        fun moverFila(alvo: Float) = escopo.launch { animate(filaP, alvo, animationSpec = spring(dampingRatio = .85f, stiffness = Spring.StiffnessMedium)) { v, _ -> filaP = v } }
        val arraste = rememberDraggableState { d ->
            if (d < 0f || filaP > 0f) filaP = (filaP - d / painelPx).coerceIn(0f, 1f)
            else descida = (descida + d).coerceAtLeast(0f)
        }
        val parar: (Float) -> Unit = { v ->
            escopo.launch {
                if (filaP > 0f) {
                    // Um arrasto curto já basta: de fechada, passou de 28% abre; de aberta, passou de 30% para baixo fecha.
                    val alvo = when { v < -600f -> 1f; v > 600f -> 0f; abertaAntes -> if (filaP < .7f) 0f else 1f; else -> if (filaP > .28f) 1f else 0f }
                    animate(filaP, alvo, animationSpec = spring(dampingRatio = .85f, stiffness = Spring.StiffnessMedium)) { x, _ -> filaP = x }
                } else if (descida > 0f) {
                    if (descida > alturaPx * .2f || v > 1500f) {
                        animate(descida, alturaPx, animationSpec = tween(180)) { x, _ -> descida = x }
                        acoes.fechar()
                    } else animate(descida, 0f, animationSpec = spring(dampingRatio = .8f, stiffness = Spring.StiffnessMedium)) { x, _ -> descida = x }
                }
            }
        }
        BackHandler(enabled = filaP > 0f) { moverFila(0f) }
        Column(
            Modifier.fillMaxSize().draggable(arraste, Orientation.Vertical, onDragStarted = { abertaAntes = filaP > .5f }, onDragStopped = { parar(it) })
                .graphicsLayer { translationY = descida }
                .statusBarsPadding().navigationBarsPadding().align(Alignment.TopCenter).widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = acoes.fechar) { Icon(Icons.Rounded.KeyboardArrowDown, "Fechar o player") }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOCANDO DE", fontSize = 12.5.sp, letterSpacing = .3.sp, color = c.onSurfaceVariant)
                    Text(estado.origem, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
                IconButton(onClick = acoes.mais) { Icon(Icons.Rounded.MoreVert, "Mais opções") }
            }
            // A capa e os títulos saem para um lado e a música nova entra do outro (próxima: da direita; anterior: da esquerda).
            val avanca = estado.indice >= indiceAntes
            SideEffect { indiceAntes = estado.indice }
            val troca: AnimatedContentTransitionScope<Musica>.() -> ContentTransform = {
                val k = if (avanca) 1 else -1
                (slideInHorizontally(spring(dampingRatio = .85f, stiffness = 420f)) { it * k / 2 } + scaleIn(spring(stiffness = 420f), .88f)) togetherWith
                    (slideOutHorizontally(tween(220)) { -it * k / 2 } + scaleOut(tween(220), .88f))
            }
            AnimatedContent(musica, Modifier.weight(1f).fillMaxWidth(), transitionSpec = troca, contentKey = { it.id }, label = "capa") { m ->
                // O clipe só existe para músicas do YouTube Music, e a música de agora é a única que pode mostrá-lo.
                val temClipe = m.videoId != null && !m.id.startsWith(Jukebox.PREFIXO_ID)
                val doClipe = clipe is EstadoClipe.Ligado && clipe.musicaId == m.id
                val procurando = clipe is EstadoClipe.Procurando && clipe.musicaId == m.id
                val estadoDele = if (doClipe || procurando) clipe else EstadoClipe.Desligado
                Box(Modifier.fillMaxSize().padding(horizontal = if (doClipe) 16.dp else 32.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                    if (clipe is EstadoClipe.Ligado && doClipe) {
                        VideoDoClipe(clipe.player, clipe.sincronizado, estado.tocando, acoes.alternarClipe, Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                            SeloClipe(estadoDele, acoes.alternarClipe, Modifier.align(Alignment.BottomEnd).padding(10.dp))
                        }
                    } else {
                        Box(Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1f)) {
                            val forma = formato.forma()
                            Box(Modifier.fillMaxSize().clip(forma).then(if (temClipe) Modifier.clickable(onClickLabel = "Ver o clipe", onClick = acoes.alternarClipe) else Modifier)) {
                                Capa(m, Modifier.fillMaxSize(), forma)
                            }
                            if (temClipe) SeloClipe(estadoDele, acoes.alternarClipe, Modifier.align(Alignment.BottomEnd).padding(6.dp))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimatedContent(musica, Modifier.weight(1f), transitionSpec = troca, contentKey = { it.id }, label = "titulo") { m ->
                    Column {
                        Text(m.titulo, Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_000, repeatDelayMillis = 3_000), fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        NomeDoArtista(m, acoes.verArtista, estilo = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp), cor = c.onSurfaceVariant)
                        // Informação de apoio, sem destaque: o espaço fica reservado para a tela não pular quando ela chega.
                        if (m.videoId != null && !m.id.startsWith(Jukebox.PREFIXO_ID)) {
                            Text(estatisticas[m.id]?.linha().orEmpty().ifEmpty { " " }, Modifier.padding(top = 2.dp), fontSize = 13.sp, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Surface(
                    onClick = { acoes.curtir(musica.id) }, shape = RoundedCornerShape(18.dp), color = c.tertiaryContainer, contentColor = c.onTertiaryContainer,
                    modifier = Modifier.size(52.dp).graphicsLayer { scaleX = pulo.value; scaleY = pulo.value },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (curtida) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (curtida) "Tirar das curtidas" else "Curtir")
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 18.dp)) {
                // No Jukebox a música não tem fim nem posição para escolher: some a barra e o tempo total.
                val semFim = musica.id.startsWith(Jukebox.PREFIXO_ID)
                if (semFim) Spacer(Modifier.height(32.dp)) else BarraOndulada(estado.progresso, estado.tocando, acoes.buscar)
                Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                    Text(tempo(estado.posicaoMs), fontSize = 13.sp, color = c.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(if (semFim) "sem fim" else tempo(musica.duracaoMs), fontSize = 13.sp, color = c.onSurfaceVariant)
                }
            }
            // Os cinco botões somam 384 dp; em telas estreitas encolhem juntos para o aleatório e o repetir nunca saírem da tela.
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 16.dp), contentAlignment = Alignment.Center) {
                val k = (maxWidth / 384.dp).coerceAtMost(1f)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp * k), verticalAlignment = Alignment.CenterVertically) {
                    BotaoGrupo(Icons.Rounded.Shuffle, if (estado.aleatorio) "Desligar aleatório" else "Ligar aleatório", 52.dp * k, 64.dp * k, 20.dp * k,
                        if (estado.aleatorio) c.secondaryContainer else c.surfaceContainerHigh, if (estado.aleatorio) c.onSecondaryContainer else c.onSurfaceVariant, 24.dp * k, acoes.aleatorio)
                    BotaoGrupo(Icons.Rounded.SkipPrevious, "Música anterior", 72.dp * k, 80.dp * k, 24.dp * k, c.surfaceContainerHighest, c.onSurface, 32.dp * k, acoes.anterior)
                    BotaoGrupo(if (estado.tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (estado.tocando) "Pausar" else "Tocar", 112.dp * k, 96.dp * k, 32.dp * k, c.primary, c.onPrimary, 44.dp * k, acoes.tocarPausar)
                    BotaoGrupo(Icons.Rounded.SkipNext, "Próxima música", 72.dp * k, 80.dp * k, 24.dp * k, c.surfaceContainerHighest, c.onSurface, 32.dp * k, acoes.proxima)
                    val rep = estado.repetir != Repetir.Nao
                    BotaoGrupo(if (estado.repetir == Repetir.Uma) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        when (estado.repetir) { Repetir.Nao -> "Repetir a fila"; Repetir.Tudo -> "Repetir só esta música"; Repetir.Uma -> "Desligar repetir" }, 52.dp * k, 64.dp * k, 20.dp * k,
                        if (rep) c.secondaryContainer else c.surfaceContainerHigh, if (rep) c.onSecondaryContainer else c.onSurfaceVariant, 24.dp * k, acoes.repetir)
                }
            }
            Spacer(Modifier.height(20.dp))
            // Alça da fila: puxar para cima (ou tocar em Fila) abre a lista das próximas.
            Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(c.outlineVariant))
            Surface(shape = RoundedCornerShape(32.dp), color = c.surfaceContainerHigh, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 18.dp).fillMaxWidth()) {
                Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val timerLigado = estado.timerFimMs != null || estado.timerFimDaMusica
                    val somMudado = velocidade != 1f || tom != 1f
                    ItemBarra(Icons.AutoMirrored.Rounded.QueueMusic, "Fila", false, "Fila") { moverFila(1f) }
                    ItemBarra(Icons.Rounded.Lyrics, "Letra", false, "Letra", acoes.abrirLetra)
                    ItemBarra(Icons.Rounded.Bedtime, "Timer", timerLigado, if (timerLigado) "Timer ligado" else "Timer") { timer = true }
                    ItemBarra(Icons.Rounded.Speed, "Som", somMudado, "Velocidade, tom e equalizador") { som = true }
                }
            }
        }
        if (filaP > 0f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = filaP }.background(Color.Black.copy(alpha = .5f)).pointerInput(Unit) { detectTapGestures { moverFila(0f) } })
            Surface(
                Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).fillMaxWidth().height(with(LocalDensity.current) { painelPx.toDp() })
                    .graphicsLayer { translationY = (1f - filaP) * painelPx },
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), color = c.surfaceContainerLow,
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.fillMaxWidth().draggable(arraste, Orientation.Vertical, onDragStarted = { abertaAntes = filaP > .5f }, onDragStopped = { parar(it) }).padding(top = 12.dp, bottom = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(c.outlineVariant)) }
                    FolhaFila(estado, acoes, modoFila)
                }
            }
        }
    }
    if (timer) ModalBottomSheet(onDismissRequest = { timer = false }) {
        Text("Parar de tocar", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        val fim = estado.timerFimMs
        if (fim != null || estado.timerFimDaMusica) Text(
            if (fim != null) "Para às " + DateFormat.getTimeFormat(LocalContext.current).format(Date(fim)) else "Para quando esta música acabar",
            Modifier.padding(horizontal = 24.dp), color = c.primary, style = MaterialTheme.typography.bodyMedium,
        )
        Column(Modifier.padding(bottom = 24.dp)) {
            ListItem(headlineContent = { Text("No fim desta música") }, colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickableSemCor { acoes.timerFimDaMusica(); timer = false })
            listOf(5, 15, 30, 45, 60, 90).forEach { m ->
                ListItem(headlineContent = { Text(if (m < 60) "$m minutos" else if (m == 60) "1 hora" else "1 hora e meia") },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickableSemCor { acoes.timer(m); timer = false })
            }
            if (fim != null || estado.timerFimDaMusica) ListItem(headlineContent = { Text("Desligar o timer", color = c.error) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickableSemCor { acoes.timer(null); timer = false })
        }
    }
    if (som) ModalBottomSheet(onDismissRequest = { som = false }) {
        FolhaSom(velocidade, tom, acoes.mudarSom) { som = false; acoes.abrirEqualizador() }
    }
}

/** O botão pequeno do clipe, sempre à vista sobre a capa (tocar na capa faz o mesmo): ver o clipe, ver a capa, ou cancelar a busca. */
@Composable
private fun SeloClipe(clipe: EstadoClipe, aoClicar: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val procurando = clipe is EstadoClipe.Procurando
    val ligado = clipe is EstadoClipe.Ligado
    Surface(onClick = aoClicar, shape = RoundedCornerShape(16.dp), color = c.secondaryContainer, contentColor = c.onSecondaryContainer, modifier = modifier) {
        Row(Modifier.height(44.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (procurando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.onSecondaryContainer)
            else Icon(if (ligado) Icons.Rounded.Image else Icons.Rounded.Videocam, null, Modifier.size(20.dp))
            Text(if (procurando) "Procurando o clipe" else if (ligado) "Ver a capa" else "Ver o clipe", fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

/** O vídeo do clipe no lugar da capa, no formato do próprio vídeo; tocar nele volta para a capa. */
@Composable
private fun VideoDoClipe(player: ExoPlayer, sincronizado: StateFlow<Boolean>, tocando: Boolean, aoClicar: () -> Unit, modifier: Modifier, selo: @Composable BoxScope.() -> Unit) {
    fun proporcao(v: VideoSize) = if (v.width > 0 && v.height > 0) v.width * v.pixelWidthHeightRatio / v.height else 16f / 9f
    var forma by remember(player) { mutableFloatStateOf(proporcao(player.videoSize)) }
    var quadro by remember(player) { mutableStateOf(false) }
    val sincronizou by sincronizado.collectAsState()
    // Com a música tocando, o vídeo só aparece quando alcança o áudio; parada, mostra o primeiro quadro assim que ele existir.
    val mostrar = quadro && (sincronizou || !tocando)
    DisposableEffect(player) {
        val ouvinte = object : androidx.media3.common.Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) { forma = proporcao(videoSize) }
            override fun onRenderedFirstFrame() { quadro = true }
        }
        player.addListener(ouvinte)
        onDispose { player.removeListener(ouvinte) }
    }
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Color.Black)) {
        AndroidView(
            factory = { ctx -> SurfaceView(ctx).also { player.setVideoSurfaceView(it) } },
            onRelease = { player.clearVideoSurfaceView(it) },
            modifier = Modifier.align(Alignment.Center).aspectRatio(forma.coerceIn(.3f, 4f), matchHeightConstraintsFirst = forma < 16f / 9f),
        )
        // O vídeo é uma view de verdade, que engole o toque; esta camada transparente deixa o toque chegar ao app.
        Box(Modifier.matchParentSize().clickable(onClickLabel = "Voltar para a capa", onClick = aoClicar))
        if (!mostrar) Box(Modifier.matchParentSize().background(Color.Black), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp, color = Color.White)
        }
        selo()
    }
}

/** Fila: toque para tocar, arraste pela alça para mudar a ordem, deslize para a esquerda para tirar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.FolhaFila(estado: EstadoTocador, acoes: AcoesPlayer, modoFila: ModoFila) {
    val c = MaterialTheme.colorScheme
    var salvando by remember { mutableStateOf(false) }
    // Chave estável por música (a mesma música pode aparecer duas vezes).
    fun chaves(fila: List<Musica>): List<String> {
        val vistas = HashMap<String, Int>()
        return fila.map { m -> val n = (vistas[m.id] ?: 0) + 1; vistas[m.id] = n; "${m.id}#$n" }
    }
    val itens = remember { mutableStateListOf<Pair<String, Musica>>() }
    var arrastada by remember { mutableStateOf<String?>(null) }
    var deslocamento by remember { mutableFloatStateOf(0f) }
    var de by remember { mutableIntStateOf(-1) }
    LaunchedEffect(estado.fila) {
        if (arrastada == null) { itens.clear(); itens.addAll(chaves(estado.fila).zip(estado.fila)) }
    }
    val chaveAtual = remember(estado.fila, estado.indice) { chaves(estado.fila).getOrNull(estado.indice) }
    val alturaPx = with(LocalDensity.current) { 72.dp.toPx() }
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Fila · ${estado.origem}", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        IconButton(onClick = { salvando = true }) { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Salvar a fila como playlist") }
    }
    // O que entra quando a fila acaba: o modo vale para as músicas que o app adiciona sozinho.
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ModoFila.entries.forEach { m ->
            FilterChip(
                selected = m == modoFila, onClick = { acoes.mudarModoFila(m) }, label = { Text(m.rotulo, maxLines = 1, softWrap = false) },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.secondaryContainer, selectedLabelColor = c.onSecondaryContainer),
            )
        }
    }
    Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(modoFila.detalhe, Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        if (estado.indice + 1 < estado.fila.size) TextButton(onClick = acoes.limparProximas, Modifier.heightIn(min = 48.dp)) { Text("Limpar as próximas") }
    }
    val lista = rememberLazyListState(initialFirstVisibleItemIndex = estado.indice.coerceAtLeast(0))
    LazyColumn(Modifier.weight(1f).navigationBarsPadding(), state = lista, contentPadding = PaddingValues(bottom = 24.dp)) {
        itemsIndexed(itens, key = { _, it -> it.first }) { i, (k, m) ->
            val atual = k == chaveAtual
            val emArrasto = k == arrastada
            val estadoDeslize = rememberSwipeToDismissBoxState()
            val posAtual = itens.indexOfFirst { it.first == chaveAtual }
            val auto = m.id in estado.automaticas
            // Rótulos que dizem de onde vem cada trecho da fila.
            val rotulo = when {
                atual -> "Tocando agora"
                i == 0 && posAtual > 0 -> "Já tocadas"
                auto && i > posAtual && (i - 1 == posAtual || itens[i - 1].second.id !in estado.automaticas) -> "Automáticas · ${modoFila.rotulo}"
                i == posAtual + 1 -> "A seguir"
                else -> null
            }
            Column(
                Modifier
                    .zIndex(if (emArrasto) 1f else 0f)
                    .graphicsLayer { translationY = if (emArrasto) deslocamento else 0f }
                    .then(if (emArrasto) Modifier else Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)),
            ) {
            if (rotulo != null) Text(rotulo, Modifier.padding(start = 24.dp, top = 14.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = c.primary)
            SwipeToDismissBox(
                state = estadoDeslize,
                enableDismissFromStartToEnd = false,
                enableDismissFromEndToStart = !atual,
                gesturesEnabled = !atual && arrastada == null,
                onDismiss = { acoes.removerDaFila(itens.indexOfFirst { it.first == k }) },
                backgroundContent = {
                    Box(Modifier.fillMaxSize().background(c.errorContainer).padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd) {
                        Icon(Icons.Rounded.Delete, null, tint = c.onErrorContainer)
                    }
                },
            ) {
                ListItem(
                    headlineContent = { Text(m.titulo, fontWeight = if (atual) FontWeight.Bold else null) },
                    supportingContent = { Text("${m.artista} · ${tempo(m.duracaoMs)}") },
                    leadingContent = { Capa(m, Modifier.size(48.dp), RoundedCornerShape(12.dp)) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (atual) Icon(Icons.Rounded.GraphicEq, "Tocando agora", tint = c.primary, modifier = Modifier.padding(end = 4.dp))
                            Box(
                                Modifier.size(48.dp).semantics { contentDescription = "Arrastar ${m.titulo}" }.pointerInput(k) {
                                    detectDragGestures(
                                        onDragStart = { arrastada = k; deslocamento = 0f; de = itens.indexOfFirst { it.first == k } },
                                        onDrag = { mudanca, d ->
                                            mudanca.consume()
                                            deslocamento += d.y
                                            // Troca de lugar quando passa da metade da vizinha (cada linha tem a altura do seu texto).
                                            val pos = itens.indexOfFirst { it.first == k }
                                            val visiveis = lista.layoutInfo.visibleItemsInfo
                                            val proxima = visiveis.firstOrNull { it.index == pos + 1 }?.size?.toFloat() ?: alturaPx
                                            val anterior = visiveis.firstOrNull { it.index == pos - 1 }?.size?.toFloat() ?: alturaPx
                                            if (deslocamento > proxima / 2 && pos < itens.lastIndex) {
                                                itens.add(pos + 1, itens.removeAt(pos)); deslocamento -= proxima
                                            } else if (deslocamento < -anterior / 2 && pos > 0) {
                                                itens.add(pos - 1, itens.removeAt(pos)); deslocamento += anterior
                                            }
                                        },
                                        onDragEnd = {
                                            val para = itens.indexOfFirst { it.first == k }
                                            arrastada = null; deslocamento = 0f
                                            if (de >= 0 && para >= 0 && para != de) acoes.moverNaFila(de, para)
                                        },
                                        onDragCancel = {
                                            val para = itens.indexOfFirst { it.first == k }
                                            arrastada = null; deslocamento = 0f
                                            if (de >= 0 && para >= 0 && para != de) acoes.moverNaFila(de, para)
                                        },
                                    )
                                },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Rounded.DragHandle, null, tint = c.onSurfaceVariant) }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = if (atual) c.secondaryContainer else if (emArrasto) c.surfaceContainerHighest else c.surfaceContainerLow),
                    modifier = Modifier.clickableSemCor { acoes.irPara(itens.indexOfFirst { it.first == k }.takeIf { it >= 0 } ?: i) },
                )
            }
            }
        }
        if (estado.carregandoFila) item(key = "carregando") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Text("Buscando músicas para completar a fila", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
        }
    }
    if (salvando) DialogoNovaPlaylist(aoFechar = { salvando = false }, titulo = "Salvar a fila", inicial = estado.origem, confirmar = "Salvar") { nome, noYt ->
        salvando = false; acoes.salvarFila(nome, noYt)
    }
}

/** Velocidade e tom do tocador, e o atalho para o equalizador. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolhaSom(velocidade: Float, tom: Float, aoMudar: (Float, Float) -> Unit, aoEqualizador: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Som", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Velocidade", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.5f, 0.75f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 2f).forEach { v ->
                FilterChip(selected = abs(velocidade - v) < 0.01f, onClick = { aoMudar(v, tom) },
                    label = { Text(if (v == 1f) "Normal" else "${v.toString().removeSuffix(".0")}x") }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        val semitons = (12 * ln(tom.toDouble()) / ln(2.0)).roundToInt()
        Text("Tom", style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalIconButton(onClick = { aoMudar(velocidade, 2.0.pow((semitons - 1).coerceAtLeast(-6) / 12.0).toFloat()) }, Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Remove, "Abaixar o tom")
            }
            Text(if (semitons == 0) "Original" else "%+d semitons".format(semitons), Modifier.widthIn(min = 110.dp), textAlign = TextAlign.Center)
            FilledTonalIconButton(onClick = { aoMudar(velocidade, 2.0.pow((semitons + 1).coerceAtMost(6) / 12.0).toFloat()) }, Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Add, "Subir o tom")
            }
        }
        if (velocidade != 1f || tom != 1f) TextButton(onClick = { aoMudar(1f, 1f) }, Modifier.heightIn(min = 48.dp)) { Text("Voltar velocidade e tom ao normal") }
        Surface(onClick = aoEqualizador, shape = RoundedCornerShape(20.dp), color = c.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Rounded.Equalizer, null)
                Column(Modifier.weight(1f)) {
                    Text("Equalizador", style = MaterialTheme.typography.titleSmall)
                    Text("Graves, agudos e predefinições", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RowScope.ItemBarra(icone: ImageVector, texto: String, ligado: Boolean, descricao: String, aoClicar: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = aoClicar, shape = RoundedCornerShape(24.dp),
        color = if (ligado) c.secondaryContainer else Color.Transparent, contentColor = if (ligado) c.onSecondaryContainer else c.onSurface,
        modifier = Modifier.weight(1f).semantics { contentDescription = descricao },
    ) {
        Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            Icon(icone, null, Modifier.size(22.dp))
            Text(texto, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
        }
    }
}
