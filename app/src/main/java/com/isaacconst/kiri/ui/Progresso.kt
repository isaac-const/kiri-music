package com.isaacconst.kiri.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.dados.LinhaProgresso
import com.isaacconst.kiri.idioma.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val PERIODO_ONDA_MS = 1600f

/**
 * Barra de progresso do player, no desenho escolhido em [linha]. Toque ou arraste para mudar a posição.
 * [semente] dá a cada música o seu desenho no estilo Barras. Sem [aoBuscar], é só uma prévia.
 */
@Composable
fun BarraProgresso(
    linha: LinhaProgresso,
    progresso: Float,
    tocando: Boolean,
    semente: Int,
    modifier: Modifier = Modifier,
    altura: Dp = 32.dp,
    aoBuscar: ((Float) -> Unit)? = null,
) {
    val cor = MaterialTheme.colorScheme.primary
    val trilho = MaterialTheme.colorScheme.onSurface.copy(alpha = .22f)
    var arrastando by remember { mutableStateOf<Float?>(null) }
    val buscar by rememberUpdatedState(aoBuscar)
    val ondula = linha == LinhaProgresso.Onda
    val amplitude by animateFloatAsState(if (tocando) 1f else 0f, tween(400), label = "amplitude")
    // A onda anda a 20 quadros por segundo e só enquanto toca. Cada quadro novo redesenha a janela inteira,
    // então uma animação a 60 quadros por segundo, que continuava até com a música pausada, deixava o player pesado.
    val fase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(tocando, ondula) {
        if (!tocando || !ondula) return@LaunchedEffect
        val inicio = System.nanoTime() - (fase.floatValue / (2 * PI).toFloat() * PERIODO_ONDA_MS * 1_000_000L).toLong()
        while (true) {
            fase.floatValue = ((System.nanoTime() - inicio) / 1_000_000f % PERIODO_ONDA_MS) / PERIODO_ONDA_MS * (2 * PI).toFloat()
            delay(50)
        }
    }
    val valor = (arrastando ?: progresso).coerceIn(0f, 1f)
    val descricao = tr("Posição da música")
    val toques = if (aoBuscar == null) Modifier else Modifier
        .semantics { contentDescription = descricao }
        .pointerInput(Unit) { detectTapGestures { buscar?.invoke((it.x / size.width).coerceIn(0f, 1f)) } }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { arrastando = (it.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = { arrastando?.let { v -> buscar?.invoke(v) }; arrastando = null },
                onDragCancel = { arrastando = null },
            ) { change, _ -> arrastando = (change.position.x / size.width).coerceIn(0f, 1f) }
        }
    Canvas(modifier.fillMaxWidth().height(altura).then(toques)) {
        val segurando = arrastando != null
        when (linha) {
            LinhaProgresso.Onda -> onda(valor, fase.floatValue, amplitude, cor, trilho, segurando)
            LinhaProgresso.Reta -> reta(valor, cor, trilho, segurando)
            LinhaProgresso.Fina -> fina(valor, cor, trilho, segurando)
            LinhaProgresso.Grossa -> grossa(valor, cor, trilho, segurando)
            LinhaProgresso.Barras -> barras(valor, semente, cor, trilho, segurando)
        }
    }
}

/** O marcador em traço vertical, como no Material 3. */
private fun DrawScope.marcador(x: Float, cor: Color, segurando: Boolean) {
    val alt = 26.dp.toPx()
    val larg = if (segurando) 6.dp.toPx() else 4.dp.toPx()
    drawRoundRect(cor, Offset(x - larg / 2, center.y - alt / 2), Size(larg, alt), CornerRadius(larg / 2))
}

private fun DrawScope.onda(valor: Float, fase: Float, amplitude: Float, cor: Color, trilho: Color, segurando: Boolean) {
    val meio = center.y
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
    marcador(x, cor, segurando)
}

private fun DrawScope.reta(valor: Float, cor: Color, trilho: Color, segurando: Boolean) {
    val x = size.width * valor
    val e = 10.dp.toPx()
    val folga = 7.dp.toPx()
    val topo = center.y - e / 2
    if (x - folga > 0) drawRoundRect(cor, Offset(0f, topo), Size(x - folga, e), CornerRadius(e / 2))
    if (x + folga < size.width) drawRoundRect(trilho, Offset(x + folga, topo), Size(size.width - x - folga, e), CornerRadius(e / 2))
    marcador(x, cor, segurando)
}

private fun DrawScope.fina(valor: Float, cor: Color, trilho: Color, segurando: Boolean) {
    val x = size.width * valor
    val e = 2.5.dp.toPx()
    drawLine(trilho, Offset(0f, center.y), Offset(size.width, center.y), e, StrokeCap.Round)
    drawLine(cor, Offset(0f, center.y), Offset(x, center.y), e, StrokeCap.Round)
    val raio = if (segurando) 9.dp.toPx() else 6.dp.toPx()
    drawCircle(cor, raio, Offset(x.coerceIn(raio, size.width - raio), center.y))
}

private fun DrawScope.grossa(valor: Float, cor: Color, trilho: Color, segurando: Boolean) {
    val e = if (segurando) 20.dp.toPx() else 14.dp.toPx()
    val topo = center.y - e / 2
    drawRoundRect(trilho, Offset(0f, topo), Size(size.width, e), CornerRadius(e / 2))
    // O preenchido nunca fica menor que uma bolinha, para o começo da música continuar arredondado.
    drawRoundRect(cor, Offset(0f, topo), Size((size.width * valor).coerceAtLeast(e), e), CornerRadius(e / 2))
}

private fun DrawScope.barras(valor: Float, semente: Int, cor: Color, trilho: Color, segurando: Boolean) {
    val largura = 3.dp.toPx()
    val passo = 5.dp.toPx()
    val quantas = (size.width / passo).toInt().coerceAtLeast(1)
    val sobra = (size.width - quantas * passo + (passo - largura)) / 2
    val s = (abs(semente % 1000)) / 7f
    val corte = size.width * valor
    repeat(quantas) { i ->
        // Desenho fixo por música: parece uma onda sonora, mas não é a forma do áudio de verdade.
        val h = (.25f + .75f * abs(sin(i * .37f + s) * cos(i * .91f + s * 2))) * size.height * if (segurando) 1f else .85f
        val x = sobra + i * passo
        drawRoundRect(if (x + largura / 2 <= corte) cor else trilho, Offset(x, center.y - h / 2), Size(largura, h), CornerRadius(largura / 2))
    }
}
