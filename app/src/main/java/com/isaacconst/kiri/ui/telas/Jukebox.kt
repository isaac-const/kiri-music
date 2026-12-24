package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.jukebox.EstadoJukebox
import com.isaacconst.kiri.jukebox.Jukebox
import com.isaacconst.kiri.jukebox.Pista
import com.isaacconst.kiri.ui.tempo
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import com.isaacconst.kiri.ui.nomeDaMusica

/**
 * Jukebox infinito: o Kiri escuta a música, acha as batidas e, ao tocar, salta de uma batida para outra parecida
 * para a música não acabar. No círculo, cada batida é um traço; ele cresce a cada vez que a batida toca e a cor vem do timbre.
 */
@Composable
fun TelaJukebox(
    estado: EstadoJukebox,
    tocando: Boolean,
    frequencia: Int,
    posicaoAgora: () -> Long,
    aoVoltar: () -> Unit,
    aoTocarPausar: () -> Unit,
    aoSaltar: (Int) -> Unit,
    aoSaltarAgora: () -> Unit,
    aoFrequencia: (Int) -> Unit,
    aoTentarDeNovo: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar, tr("Jukebox infinito"))
        when (estado) {
            is EstadoJukebox.Ocioso -> Nota(tr("Escolha uma música no menu dela, em Jukebox infinito."))
            is EstadoJukebox.Preparando -> Preparando(estado, aoVoltar)
            is EstadoJukebox.Erro -> Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(nomeDaMusica(estado.musica), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(estado.mensagem, style = MaterialTheme.typography.bodyLarge)
                Button(onClick = aoTentarDeNovo, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(tr("Tentar de novo")) }
                OutlinedButton(onClick = aoVoltar, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(tr("Voltar")) }
            }
            is EstadoJukebox.Pronto -> Pronto(estado, tocando, frequencia, posicaoAgora, aoTocarPausar, aoSaltar, aoSaltarAgora, aoFrequencia)
        }
    }
}

@Composable
private fun Preparando(e: EstadoJukebox.Preparando, aoCancelar: () -> Unit) {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(nomeDaMusica(e.musica), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(e.musica.artista, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        LinearProgressIndicator(progress = { e.progresso.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(top = 12.dp))
        Text("${e.etapa}, ${(e.progresso * 100).roundToInt()}%", style = MaterialTheme.typography.bodyLarge)
        Text(
            tr("O Kiri escuta a música inteira para achar as batidas e ver quais soam iguais. Leva alguns segundos."),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = aoCancelar, Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = 8.dp)) { Text(tr("Cancelar")) }
    }
}

@Composable
private fun Pronto(
    e: EstadoJukebox.Pronto, tocando: Boolean, frequencia: Int, posicaoAgora: () -> Long,
    aoTocarPausar: () -> Unit, aoSaltar: (Int) -> Unit, aoSaltarAgora: () -> Unit, aoFrequencia: (Int) -> Unit,
) {
    val pista = Jukebox.pista ?: return Nota(tr("O Jukebox foi fechado. Abra de novo no menu da música."))
    var atual by remember { mutableIntStateOf(0) }
    var inspecionada by remember { mutableStateOf<Int?>(null) }
    var ms by remember { mutableLongStateOf(0L) }
    var tique by remember { mutableLongStateOf(0L) }
    // Atualiza umas 30 vezes por segundo: acompanha a posição do tocador, conta batidas e saltos e redesenha.
    LaunchedEffect(pista) {
        var ultimo = 0L
        while (true) {
            androidx.compose.runtime.withFrameMillis { t ->
                if (t - ultimo >= 33) {
                    ultimo = t
                    val agora = posicaoAgora()
                    ms = agora
                    Jukebox.acompanhar(agora)?.let { atual = it.first }
                    tique = t
                }
            }
        }
    }
    val destinos = (inspecionada ?: atual).let { pista.grafo.arestas.getOrNull(it)?.size ?: 0 }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Text(nomeDaMusica(e.musica), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(e.musica.artista, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Circulo(
            pista, atual, tique, inspecionada,
            aoInspecionar = { inspecionada = it }, aoSaltar = aoSaltar,
            Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).aspectRatio(1f),
        )
        Text(
            if (inspecionada != null) when (destinos) { 0 -> tr("Batida {0}: sem saltos parecidos", inspecionada!! + 1); 1 -> tr("Batida {0}: pode saltar para 1 lugar", inspecionada!! + 1); else -> tr("Batida {0}: pode saltar para {1} lugares", inspecionada!! + 1, destinos) }
            else tr("Batida {0} de {1}", atual + 1, pista.quantas),
            Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp)) {
            Dado("%.0f".format(pista.bpm), tr("batidas por minuto"), Modifier.weight(1f))
            Dado(Jukebox.saltos.toString().also { tique }, tr("saltos ouvidos"), Modifier.weight(1f))
            Dado(pista.grafo.total.toString(), tr("saltos possíveis"), Modifier.weight(1f))
            Dado(tempo(ms), tr("tempo tocando"), Modifier.weight(1f))
        }
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilledIconButton(onClick = aoTocarPausar, Modifier.size(64.dp)) {
                Icon(if (tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (tocando) tr("Pausar") else tr("Tocar"), Modifier.size(32.dp))
            }
            OutlinedButton(onClick = aoSaltarAgora, Modifier.heightIn(min = 52.dp)) {
                Icon(Icons.Rounded.Shuffle, null, Modifier.padding(end = 8.dp))
                Text(tr("Saltar agora"))
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Saltos"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(tr("Poucos"), tr("Normais"), tr("Muitos")).forEachIndexed { i, nome ->
                FilterChip(selected = frequencia == i, onClick = { aoFrequencia(i) }, label = { Text(nome) }, modifier = Modifier.heightIn(min = 44.dp))
            }
        }
        Nota(tr("Toque numa batida do círculo para ir até ela. Segure ou arraste o dedo pelo círculo para ver os saltos possíveis de cada batida sem saltar: o traço cresce a cada vez que a batida toca e a cor vem do timbre."))
    }
}

@Composable
private fun Dado(valor: String, rotulo: String, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.padding(horizontal = 4.dp)) {
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Cor de uma batida: matiz e saturação vêm do timbre; o brilho muda com o tema para manter 3:1 de contraste com o fundo. */
private fun corDaBatida(pista: Pista, i: Int, escuro: Boolean): Color {
    val t = pista.tons[i]
    return if (escuro) Color.hsv(t[0] * 360f, min(t[1], 0.6f), 0.95f) else Color.hsv(t[0] * 360f, t[1], 0.48f)
}

@Composable
private fun Circulo(
    pista: Pista, atual: Int, tique: Long, inspecionada: Int?,
    aoInspecionar: (Int?) -> Unit, aoSaltar: (Int) -> Unit, modifier: Modifier,
) {
    val n = pista.quantas
    val escuro = MaterialTheme.colorScheme.surface.let { (it.red + it.green + it.blue) / 3f < 0.5f }
    val neutra = MaterialTheme.colorScheme.onSurface
    val destaque = MaterialTheme.colorScheme.primary
    val folga = LocalViewConfiguration.current.touchSlop
    val cores = remember(pista, escuro) { Array(n) { corDaBatida(pista, it, escuro) } }
    val descricao = tr("Círculo com as {0} batidas da música. Toque numa batida para ir até ela.", n)
    Canvas(
        modifier
            .semantics { contentDescription = descricao }
            .pointerInput(pista) {
                val cx = size.width / 2f; val cy = size.height / 2f
                val raio = min(cx, cy) - 10.dp.toPx()
                val r0 = raio * 0.66f
                fun batidaEm(p: Offset): Int? {
                    val dx = p.x - cx; val dy = p.y - cy
                    val d = hypot(dx, dy)
                    if (d < r0 - 28.dp.toPx() || d > raio + 12.dp.toPx()) return null
                    val volta = ((atan2(dy, dx) + PI / 2) / (2 * PI) + 1) % 1
                    return (volta * n).roundToInt() % n
                }
                awaitEachGesture {
                    val toque = awaitFirstDown(requireUnconsumed = false)
                    var alvo = batidaEm(toque.position)
                    var arrastou = false
                    aoInspecionar(alvo)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        if (c.changedToUp()) { if (!arrastou && alvo != null && c.uptimeMillis - toque.uptimeMillis < 450) aoSaltar(alvo); break }
                        if (!arrastou && (c.position - toque.position).getDistance() > folga) arrastou = true
                        if (arrastou) { alvo = batidaEm(c.position); aoInspecionar(alvo) }
                        c.consume()
                    }
                    aoInspecionar(null)
                }
            },
    ) {
        tique // lido aqui para redesenhar a cada atualização
        val cx = size.width / 2f; val cy = size.height / 2f
        val centro = Offset(cx, cy)
        val raio = min(cx, cy) - 10.dp.toPx()
        val r0 = raio * 0.66f
        fun ponto(i: Int, r: Float): Offset {
            val a = -PI / 2 + 2 * PI * i / n
            return Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }
        val visitas = Jukebox.visitas
        val vMax = max(1, visitas.maxOrNull() ?: 1)
        val largura = max(1.2f, (2 * PI.toFloat() * r0 / n) * 0.8f)
        // Saltos possíveis: curvas por dentro do círculo, bem leves.
        val todas = Path()
        for (lista in pista.grafo.arestas) for (a in lista) {
            val p = ponto(a.de, r0 - 3.dp.toPx()); val q = ponto(a.para, r0 - 3.dp.toPx())
            todas.moveTo(p.x, p.y)
            todas.quadraticTo(centro.x + (p.x + q.x - 2 * cx) * 0.25f, centro.y + (p.y + q.y - 2 * cy) * 0.25f, q.x, q.y)
        }
        drawPath(todas, neutra.copy(alpha = 0.13f), style = Stroke(width = 0.8.dp.toPx()))
        // Uma batida por traço: cresce a cada vez que toca.
        for (i in 0 until n) {
            val v = visitas.getOrElse(i) { 0 }
            val comp = raio * 0.05f + raio * 0.22f * sqrt(v.toFloat() / vMax)
            drawLine(cores[i].copy(alpha = if (v == 0) 0.55f else 1f), ponto(i, r0), ponto(i, r0 + comp), strokeWidth = largura, cap = StrokeCap.Butt)
        }
        // Os saltos da batida tocada ou da que o dedo está vendo.
        val foco = inspecionada ?: atual
        for (a in pista.grafo.arestas.getOrNull(foco).orEmpty()) {
            val p = ponto(a.de, r0 - 3.dp.toPx()); val q = ponto(a.para, r0 - 3.dp.toPx())
            val c = Path().apply {
                moveTo(p.x, p.y)
                quadraticTo(centro.x + (p.x + q.x - 2 * cx) * 0.25f, centro.y + (p.y + q.y - 2 * cy) * 0.25f, q.x, q.y)
            }
            drawPath(c, cores[a.para].copy(alpha = 0.95f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            drawLine(neutra, ponto(a.para, r0 - 2.dp.toPx()), ponto(a.para, r0 + raio * 0.2f), strokeWidth = max(largura, 2.dp.toPx()))
        }
        // A batida que toca agora.
        drawLine(neutra, ponto(atual, r0 - 6.dp.toPx()), ponto(atual, raio + 4.dp.toPx()), strokeWidth = max(largura, 2.5.dp.toPx()), cap = StrokeCap.Round)
        drawCircle(destaque, 5.dp.toPx(), ponto(atual, r0 - 14.dp.toPx()))
        if (inspecionada != null) drawLine(destaque, ponto(inspecionada, r0 - 6.dp.toPx()), ponto(inspecionada, raio + 4.dp.toPx()), strokeWidth = max(largura, 3.dp.toPx()), cap = StrokeCap.Round)
    }
}
