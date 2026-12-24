package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import android.text.format.DateFormat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

/** A régua do timer: os tempos mais usados ficam igualmente espaçados e é neles que o dedo engancha. */
internal object ReguaTimer {
    val pontos = listOf(1, 5, 15, 30, 45, 60, 90, 120, 180)
    private const val IMA = .028f

    private fun fracaoDoPonto(i: Int) = i.toFloat() / (pontos.size - 1)

    fun fracao(min: Int): Float {
        val m = min.coerceIn(pontos.first(), pontos.last())
        val i = (pontos.indexOfLast { it <= m }).coerceAtMost(pontos.size - 2)
        return fracaoDoPonto(i) + (m - pontos[i]).toFloat() / (pontos[i + 1] - pontos[i]) / (pontos.size - 1)
    }

    /** Minutos na posição [f] da régua: perto de um ponto famoso, é ele; fora, de 1 em 1 até meia hora e de 5 em 5 depois. */
    fun minutos(f: Float): Int {
        val x = f.coerceIn(0f, 1f)
        pontos.indices.firstOrNull { abs(x - fracaoDoPonto(it)) <= IMA }?.let { return pontos[it] }
        val i = (x * (pontos.size - 1)).toInt().coerceAtMost(pontos.size - 2)
        val bruto = pontos[i] + (x * (pontos.size - 1) - i) * (pontos[i + 1] - pontos[i])
        return if (bruto < 30) bruto.roundToInt() else (bruto / 5).roundToInt() * 5
    }

    fun texto(min: Int): String = when {
        min < 60 -> "$min min"
        min % 60 == 0 -> "${min / 60} h"
        else -> "${min / 60} h ${min % 60} min"
    }

    fun rotulo(min: Int): String = if (min < 60) "$min" else if (min % 60 == 0) "${min / 60}h" else "${min / 60}h${min % 60}"
}

/** Folha do timer de dormir: arraste para escolher o tempo, ou pare no fim da música. */
@Composable
internal fun FolhaTimer(fimMs: Long?, fimDaMusica: Boolean, aoComecar: (Int) -> Unit, aoFimDaMusica: () -> Unit, aoDesligar: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var minutos by remember { mutableStateOf(30) }
    val ligado = fimMs != null || fimDaMusica
    val ctx = LocalContext.current
    fun horaDe(ms: Long) = DateFormat.getTimeFormat(ctx).format(Date(ms))
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(tr("Parar de tocar"), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (ligado) Text(
            if (fimMs != null) tr("Ligado: para às {0}", horaDe(fimMs)) else tr("Ligado: para quando esta música acabar"),
            Modifier.fillMaxWidth(), color = c.primary, style = MaterialTheme.typography.bodyMedium,
        )
        Text(ReguaTimer.texto(minutos), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black, color = c.onSurface)
        Text(tr("para às {0}", horaDe(System.currentTimeMillis() + minutos * 60_000L)), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        SliderTimer(minutos, { minutos = it }, Modifier.padding(top = 12.dp))
        Button(onClick = { aoComecar(minutos) }, Modifier.padding(top = 16.dp).fillMaxWidth().heightIn(min = 52.dp)) {
            Icon(Icons.Rounded.Bedtime, null)
            Text(if (ligado) tr("Trocar para {0}", ReguaTimer.texto(minutos)) else tr("Começar"), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = aoFimDaMusica, Modifier.weight(1f).heightIn(min = 52.dp)) { Text(tr("No fim desta música"), maxLines = 1) }
            if (ligado) TextButton(onClick = aoDesligar, Modifier.heightIn(min = 52.dp)) { Text(tr("Desligar"), color = c.error) }
        }
    }
}

/** Trilho grosso com os pontos famosos marcados; o botão cresce ao arrastar e vibra quando engancha num ponto. */
@Composable
private fun SliderTimer(minutos: Int, aoMudar: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val vibrar = LocalHapticFeedback.current
    val atual = rememberUpdatedState(minutos)
    val mudar = rememberUpdatedState(aoMudar)
    var arrastando by remember { mutableStateOf(false) }
    var dedo by remember { mutableFloatStateOf(0f) }
    // Arrastando, o botão segue o dedo sem atraso, mas gruda nos pontos; solto, desliza até o valor.
    val alvo = if (arrastando) { val m = ReguaTimer.minutos(dedo); if (m in ReguaTimer.pontos) ReguaTimer.fracao(m) else dedo } else ReguaTimer.fracao(minutos)
    val posicao by animateFloatAsState(alvo, spring(dampingRatio = .8f, stiffness = if (arrastando) 3_000f else Spring.StiffnessMediumLow), label = "posicao")
    val altura by animateFloatAsState(if (arrastando) 52f else 40f, spring(dampingRatio = .5f), label = "botao")
    val medidor = rememberTextMeasurer()
    val estilo = TextStyle(fontSize = 12.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
    fun escolher(f: Float) {
        dedo = f
        val m = ReguaTimer.minutos(f)
        if (m != atual.value) {
            vibrar.performHapticFeedback(if (m in ReguaTimer.pontos) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
            mudar.value(m)
        }
    }
    Canvas(
        modifier.fillMaxWidth().height(88.dp)
            .semantics {
                contentDescription = tr("Tempo até parar de tocar")
                stateDescription = ReguaTimer.texto(minutos)
                progressBarRangeInfo = ProgressBarRangeInfo(ReguaTimer.fracao(minutos), 0f..1f)
                setProgress { f -> mudar.value(ReguaTimer.minutos(f)); true }
            }
            .pointerInput(Unit) {
                val margem = 14.dp.toPx()
                fun fracao(x: Float) = ((x - margem) / (size.width - 2 * margem)).coerceIn(0f, 1f)
                awaitEachGesture {
                    val toque = awaitFirstDown(requireUnconsumed = false)
                    // Só vira arrasto quando o dedo anda para o lado; para baixo continua sendo o gesto de fechar a folha.
                    val andou = awaitHorizontalTouchSlopOrCancellation(toque.id) { mudanca, _ -> mudanca.consume() }
                    if (andou != null) {
                        arrastando = true
                        escolher(fracao(andou.position.x))
                        horizontalDrag(andou.id) { escolher(fracao(it.position.x)); if (it.positionChange().x != 0f) it.consume() }
                        arrastando = false
                    } else currentEvent.changes.firstOrNull { it.id == toque.id }?.let { fim ->
                        // Toque parado (sem arrastar nem ser tomado pela folha): vai direto ao ponto.
                        if (!fim.pressed && !fim.isConsumed) { escolher(fracao(fim.position.x)); arrastando = false }
                    }
                }
            },
    ) {
        val margem = 14.dp.toPx()
        val util = size.width - 2 * margem
        val meio = 30.dp.toPx()
        val grossura = 16.dp.toPx()
        fun xDe(f: Float) = margem + util * f
        val x = xDe(posicao)
        drawRoundRect(c.surfaceContainerHighest, Offset(margem - grossura / 2, meio - grossura / 2), Size(util + grossura, grossura), CornerRadius(grossura / 2))
        drawRoundRect(c.primary, Offset(margem - grossura / 2, meio - grossura / 2), Size(x - margem + grossura / 2, grossura), CornerRadius(grossura / 2))
        ReguaTimer.pontos.forEach { p ->
            val px = xDe(ReguaTimer.fracao(p))
            drawCircle(if (px <= x) c.onPrimary else c.onSurfaceVariant, 2.5.dp.toPx(), Offset(px, meio))
            val t = medidor.measure(ReguaTimer.rotulo(p), if (p == minutos) estilo.copy(color = c.primary, fontWeight = FontWeight.Bold) else estilo)
            drawText(t, topLeft = Offset((px - t.size.width / 2f).coerceIn(0f, size.width - t.size.width), 64.dp.toPx()))
        }
        val w = 8.dp.toPx()
        val h = altura.dp.toPx()
        drawRoundRect(c.surfaceContainerLow, Offset(x - w, meio - h / 2 - w / 2), Size(w * 2, h + w), CornerRadius(w))
        drawRoundRect(c.primary, Offset(x - w / 2, meio - h / 2), Size(w, h), CornerRadius(w / 2))
    }
}
