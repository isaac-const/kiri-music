package com.isaacconst.kiri.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import kotlin.math.abs
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.EstadoTocador
import com.isaacconst.kiri.dados.FormatoCapa
import com.isaacconst.kiri.dados.EstiloMini
import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import com.isaacconst.kiri.dados.Musica
import kotlinx.coroutines.delay
import coil3.compose.AsyncImage
import androidx.compose.material.icons.rounded.MusicNote
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FormatoCapa.forma(): Shape = when (this) {
    FormatoCapa.Biscoito -> MaterialShapes.Cookie9Sided.toShape()
    FormatoCapa.Arco -> MaterialShapes.Arch.toShape()
    // Em porcentagem: um raio fixo virava círculo na miniatura de 52 dp dos Ajustes.
    FormatoCapa.Quadrado -> RoundedCornerShape(percent = 9)
    FormatoCapa.Redondo -> CircleShape
}

@Composable
fun Capa(@DrawableRes capa: Int, modifier: Modifier = Modifier, forma: Shape = RoundedCornerShape(16.dp)) {
    Image(
        painter = painterResource(capa), contentDescription = null, contentScale = ContentScale.Crop,
        modifier = modifier.clip(forma),
    )
}

/**
 * Pede a capa do Google no tamanho em que vai aparecer (por exemplo 144 px numa linha da lista)
 * em vez da grande, para gastar menos dados e abrir mais rápido.
 */
fun miniatura(url: String?, px: Int): String? = url?.let {
    if ("googleusercontent.com" in it || "ggpht.com" in it) it.replace(Regex("=w\\d+-h\\d+"), "=w$px-h$px") else it
}

/** Capa vinda da internet ou, sem endereço, a imagem local [reserva] (ou um fundo com ícone). */
@Composable
fun Capa(url: String?, @DrawableRes reserva: Int, modifier: Modifier = Modifier, forma: Shape = RoundedCornerShape(16.dp)) {
    when {
        // O ícone fica por baixo: aparece quando a imagem falha (arquivo do aparelho sem capa, sem internet).
        url != null -> Box(modifier.clip(forma).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
        reserva != 0 -> Capa(reserva, modifier, forma)
        else -> Box(modifier.clip(forma).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
fun Capa(musica: Musica, modifier: Modifier = Modifier, forma: Shape = RoundedCornerShape(16.dp)) =
    Capa(musica.capaUrl, musica.capa, modifier, forma)

@Composable
fun TituloSecao(texto: String, modifier: Modifier = Modifier, acao: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        acao?.invoke()
    }
}

fun tempo(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

private const val PERIODO_ONDA_MS = 1600f

/**
 * Barra de progresso ondulada que dá para arrastar: a parte tocada é uma onda que anda enquanto a música toca,
 * o marcador é um traço vertical e o resto é uma linha reta.
 */
@Composable
fun BarraOndulada(
    progresso: Float,
    tocando: Boolean,
    aoBuscar: (Float) -> Unit,
    modifier: Modifier = Modifier,
    altura: Dp = 32.dp,
) {
    val cor = MaterialTheme.colorScheme.primary
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    var arrastando by remember { mutableStateOf<Float?>(null) }
    val amplitude by animateFloatAsState(if (tocando) 1f else 0f, tween(400), label = "amplitude")
    // A onda anda a 20 quadros por segundo e só enquanto toca. Cada quadro novo redesenha a janela inteira,
    // então uma animação a 60 quadros por segundo, que continuava até com a música pausada, deixava o player pesado.
    val fase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(tocando) {
        if (!tocando) return@LaunchedEffect
        val inicio = System.nanoTime() - (fase.floatValue / (2 * PI).toFloat() * PERIODO_ONDA_MS * 1_000_000L).toLong()
        while (true) {
            fase.floatValue = ((System.nanoTime() - inicio) / 1_000_000f % PERIODO_ONDA_MS) / PERIODO_ONDA_MS * (2 * PI).toFloat()
            delay(50)
        }
    }
    val valor = (arrastando ?: progresso).coerceIn(0f, 1f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(altura)
            .semantics { contentDescription = "Posição da música" }
            .pointerInput(Unit) { detectTapGestures { aoBuscar((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { arrastando = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { arrastando?.let(aoBuscar); arrastando = null },
                    onDragCancel = { arrastando = null },
                ) { change, _ -> arrastando = (change.position.x / size.width).coerceIn(0f, 1f) }
            },
    ) {
        val fase = fase.floatValue
        val meio = size.height / 2
        val x = size.width * valor
        val folga = 6.dp.toPx()
        val amp = 3.2.dp.toPx() * amplitude
        val comprimento = 22.dp.toPx()
        val espessura = 4.dp.toPx()
        if (x - folga > 0) {
            val p = Path().apply {
                moveTo(0f, meio + amp * sin(fase))
                var px = 0f
                while (px < x - folga) {
                    px = (px + 4f).coerceAtMost(x - folga)
                    lineTo(px, meio + amp * sin(2 * PI.toFloat() * px / comprimento + fase))
                }
            }
            drawPath(p, cor, style = Stroke(espessura, cap = StrokeCap.Round))
        }
        if (x + folga < size.width) {
            drawLine(trilho, Offset(x + folga + espessura / 2, meio), Offset(size.width - espessura / 2, meio), espessura, StrokeCap.Round)
        }
        val alt = 26.dp.toPx()
        val larg = if (arrastando != null) 6.dp.toPx() else 4.dp.toPx()
        drawRoundRect(cor, Offset(x - larg / 2, meio - alt / 2), Size(larg, alt), CornerRadius(larg / 2))
    }
}

/**
 * Mini player em quatro estilos (ver [EstiloMini]). Todos deslizam para o lado para trocar de
 * música e têm as mesmas ações de acessibilidade.
 */
@Composable
fun MiniPlayer(
    estado: EstadoTocador, aoAbrir: () -> Unit, aoTocarPausar: () -> Unit, aoProxima: () -> Unit, aoAnterior: () -> Unit = {},
    modifier: Modifier = Modifier, estilo: EstiloMini = EstiloMini.Cartao, aoFechar: () -> Unit = {},
) {
    val musica = estado.atual ?: return
    // Deslizar para o lado troca de música (esquerda = próxima, direita = anterior), para cima abre o
    // player e para baixo fecha o mini player.
    var arrasto by remember { mutableStateOf(Offset.Zero) }
    var eixo by remember { mutableIntStateOf(0) }
    var saindo by remember { mutableStateOf(false) }
    val saida = with(LocalDensity.current) { 180.dp.toPx() }
    val deslize by animateOffsetAsState(
        when {
            saindo -> Offset(0f, saida)
            eixo == 1 -> Offset(arrasto.x, 0f)
            eixo == 2 -> Offset(0f, (arrasto.y * .55f).coerceAtMost(saida))
            else -> Offset.Zero
        },
        if (saindo) tween(170, easing = LinearEasing) else spring(stiffness = Spring.StiffnessMedium), label = "deslize",
    )
    // Depois que o mini player desceu para fora da tela, de fato fecha.
    LaunchedEffect(saindo) { if (saindo) { delay(170); aoFechar() } }
    val limite = with(LocalDensity.current) { 72.dp.toPx() }
    val limiteAlto = with(LocalDensity.current) { 44.dp.toPx() }
    val gestos = modifier.fillMaxWidth()
        .graphicsLayer { translationX = deslize.x; translationY = deslize.y; alpha = 1f - (abs(deslize.x) / (limite * 3)).coerceAtMost(.5f) }
        .pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = {
                    when (eixo) {
                        1 -> if (arrasto.x < -limite) aoProxima() else if (arrasto.x > limite) aoAnterior()
                        2 -> if (arrasto.y < -limiteAlto) aoAbrir() else if (arrasto.y > limiteAlto) saindo = true
                    }
                    arrasto = Offset.Zero; eixo = 0
                },
                onDragCancel = { arrasto = Offset.Zero; eixo = 0 },
            ) { mudanca, d ->
                mudanca.consume()
                arrasto += d
                if (eixo == 0 && arrasto.getDistance() > 6f) eixo = if (abs(arrasto.x) > abs(arrasto.y)) 1 else 2
            }
        }
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction("Próxima música") { aoProxima(); true },
                CustomAccessibilityAction("Música anterior") { aoAnterior(); true },
                CustomAccessibilityAction("Abrir o player") { aoAbrir(); true },
                CustomAccessibilityAction("Fechar o mini player") { aoFechar(); true },
            )
        }
    val m = DadosMini(musica, estado.tocando, estado.carregando && estado.tocando, estado.progresso, aoAbrir, aoTocarPausar, aoProxima)
    when (estilo) {
        EstiloMini.Cartao -> MiniCartao(m, gestos)
        EstiloMini.Barra -> MiniBarra(m, gestos)
        EstiloMini.Pilula -> MiniPilula(m, gestos)
        EstiloMini.Expressivo -> MiniExpressivo(m, gestos)
    }
}

/** Nome do artista que abre a página dele; a setinha avisa que dá para tocar. */
@Composable
fun NomeDoArtista(
    m: Musica, aoAbrir: (Musica) -> Unit, modifier: Modifier = Modifier,
    estilo: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium, cor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val abre = m.videoId != null && m.artista.isNotBlank()
    if (!abre) { Text(m.artista, modifier, style = estilo, color = cor, maxLines = 1, overflow = TextOverflow.Ellipsis); return }
    Row(
        modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = "Ver o artista") { aoAbrir(m) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(m.artista, Modifier.weight(1f, fill = false), style = estilo, color = cor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = cor)
    }
}

/** O que cada estilo de mini player precisa para se desenhar. */
class DadosMini(
    val musica: Musica, val tocando: Boolean, val carregando: Boolean, val progresso: Float,
    val aoAbrir: () -> Unit, val aoTocarPausar: () -> Unit, val aoProxima: () -> Unit,
)

/** Título que corre devagar quando não cabe, e o artista embaixo. */
@Composable
private fun TextosMini(m: Musica, modifier: Modifier, cor: Color = Color.Unspecified, corSecundaria: Color = Color.Unspecified) {
    Column(modifier) {
        Text(
            m.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 1, color = cor,
            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_500, repeatDelayMillis = 3_000),
        )
        Text(
            m.artista, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = if (corSecundaria == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else corSecundaria,
        )
    }
}

private fun iconePlay(tocando: Boolean) = if (tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
private fun nomePlay(tocando: Boolean) = if (tocando) "Pausar" else "Tocar"

/** Cartão flutuante com o play dentro de um anel de progresso. */
@Composable
private fun MiniCartao(d: DadosMini, modifier: Modifier) {
    Surface(onClick = d.aoAbrir, modifier = modifier.height(68.dp), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 6.dp) {
        Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Capa(d.musica, Modifier.size(48.dp), RoundedCornerShape(14.dp))
            TextosMini(d.musica, Modifier.weight(1f))
            IconButton(onClick = d.aoProxima) { Icon(Icons.Rounded.SkipNext, "Próxima música") }
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = d.aoTocarPausar), contentAlignment = Alignment.Center) {
                if (d.carregando) CircularProgressIndicator(Modifier.size(46.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 4.dp)
                else CircularProgressIndicator(
                    progress = { d.progresso }, modifier = Modifier.size(46.dp),
                    color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceContainer, strokeWidth = 4.dp,
                )
                Icon(iconePlay(d.tocando), nomePlay(d.tocando), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Barra presa na navegação, de ponta a ponta, com uma linha fina de progresso em cima. */
@Composable
private fun MiniBarra(d: DadosMini, modifier: Modifier) {
    Surface(onClick = d.aoAbrir, modifier = modifier, shape = RectangleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column {
            if (d.carregando) LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp), color = MaterialTheme.colorScheme.primary, trackColor = Color.Transparent)
            else LinearProgressIndicator(
                progress = { d.progresso }, modifier = Modifier.fillMaxWidth().height(3.dp),
                color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.outlineVariant, gapSize = 0.dp, drawStopIndicator = {},
            )
            Row(Modifier.height(64.dp).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Capa(d.musica, Modifier.size(44.dp), RoundedCornerShape(8.dp))
                TextosMini(d.musica, Modifier.weight(1f))
                IconButton(onClick = d.aoTocarPausar, Modifier.size(48.dp)) { Icon(iconePlay(d.tocando), nomePlay(d.tocando), Modifier.size(30.dp)) }
                IconButton(onClick = d.aoProxima, Modifier.size(48.dp)) { Icon(Icons.Rounded.SkipNext, "Próxima música", Modifier.size(28.dp)) }
            }
        }
    }
}

/** Pílula compacta: capa redonda que gira enquanto toca, com o progresso em volta. */
@Composable
private fun MiniPilula(d: DadosMini, modifier: Modifier) {
    // A capa gira só enquanto toca (e continua de onde parou), sem animação rodando com a música pausada.
    val angulo = remember { Animatable(0f) }
    LaunchedEffect(d.tocando) {
        if (!d.tocando) return@LaunchedEffect
        while (true) {
            val resto = 360f - angulo.value % 360f
            val ms = (12_000 * resto / 360f).toInt().coerceAtLeast(1)
            val passos = (ms / 50f).coerceAtLeast(1f) // 20 passos por segundo bastam e poupam quadros
            angulo.animateTo(angulo.value + resto, tween(ms, easing = { floor(it * passos) / passos }))
        }
    }
    Surface(onClick = d.aoAbrir, modifier = modifier.height(64.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, shadowElevation = 4.dp) {
        Row(Modifier.padding(start = 6.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { d.progresso }, modifier = Modifier.size(54.dp), strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = .15f), gapSize = 0.dp,
                )
                Capa(d.musica, Modifier.size(44.dp).graphicsLayer { rotationZ = angulo.value % 360f }, CircleShape)
            }
            TextosMini(d.musica, Modifier.weight(1f), corSecundaria = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = .8f))
            IconButton(onClick = d.aoProxima, Modifier.size(48.dp)) { Icon(Icons.Rounded.SkipNext, "Próxima música") }
            Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable(onClick = d.aoTocarPausar), contentAlignment = Alignment.Center) {
                if (d.carregando) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.5.dp)
                else Icon(iconePlay(d.tocando), nomePlay(d.tocando), tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

/** Estilo expressivo: fundo na cor da música, play em forma de biscoito e progresso em onda. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniExpressivo(d: DadosMini, modifier: Modifier) {
    val fundo = MaterialTheme.colorScheme.primaryContainer
    val texto = MaterialTheme.colorScheme.onPrimaryContainer
    Surface(onClick = d.aoAbrir, modifier = modifier, shape = RoundedCornerShape(28.dp), color = fundo, contentColor = texto, shadowElevation = 6.dp) {
        Column(Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Capa(d.musica, Modifier.size(52.dp), RoundedCornerShape(16.dp))
                TextosMini(d.musica, Modifier.weight(1f), cor = texto, corSecundaria = texto.copy(alpha = .8f))
                IconButton(onClick = d.aoProxima, Modifier.size(48.dp)) { Icon(Icons.Rounded.SkipNext, "Próxima música") }
                Box(
                    Modifier.size(52.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(MaterialTheme.colorScheme.primary).clickable(onClick = d.aoTocarPausar),
                    contentAlignment = Alignment.Center,
                ) {
                    if (d.carregando) CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.5.dp)
                    else Icon(iconePlay(d.tocando), nomePlay(d.tocando), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                }
            }
            LinearWavyProgressIndicator(
                progress = { d.progresso }, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp).height(10.dp),
                color = MaterialTheme.colorScheme.primary, trackColor = texto.copy(alpha = .18f),
                amplitude = { if (d.tocando) 1f else 0f },
            )
        }
    }
}

/** Botão de play com forma de biscoito, usado nas capas grandes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayBiscoito(aoTocar: () -> Unit, modifier: Modifier = Modifier, tamanho: Dp = 56.dp) {
    Box(
        modifier.size(tamanho).clip(MaterialShapes.Cookie9Sided.toShape()).background(MaterialTheme.colorScheme.primary).clickable(onClick = aoTocar),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.PlayArrow, "Tocar", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
}

@Composable
fun Pilula(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}


/**
 * Clique com a "afundada": o item encolhe um pouco enquanto o dedo está nele e volta com mola.
 * O recorte arredondado fica por dentro da escala, então o brilho do toque acompanha a forma.
 */
fun Modifier.clicavelAnimado(forma: Shape, aoSegurar: (() -> Unit)? = null, aoClicar: () -> Unit): Modifier = composed {
    val fonte = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val apertado by fonte.collectIsPressedAsState()
    val escala by animateFloatAsState(if (apertado) .95f else 1f, spring(dampingRatio = .55f, stiffness = 520f), label = "afundar")
    this.graphicsLayer { scaleX = escala; scaleY = escala }.clip(forma)
        .combinedClickable(interactionSource = fonte, indication = androidx.compose.material3.ripple(), onLongClick = aoSegurar, onClick = aoClicar)
}
