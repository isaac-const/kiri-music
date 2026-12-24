package com.isaacconst.kiri.ui.telas

import android.content.ActivityNotFoundException
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.isaacconst.kiri.ui.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.tocador.Equalizador
import com.isaacconst.kiri.tocador.InfoEq
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun Titulo(texto: String) =
    Text(texto, Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)

@Composable
internal fun Nota(texto: String) = Text(
    texto, Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** Linha com título, texto e um botão à direita. */
@Composable
internal fun LinhaAcao(titulo: String, texto: String, botao: String, ativo: Boolean = true, aoClicar: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            if (texto.isNotEmpty()) Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = aoClicar, enabled = ativo, modifier = Modifier.heightIn(min = 48.dp)) { Text(botao) }
    }
}

private fun mb(v: Float) = when {
    v >= 1024 -> "%.1f GB".format(v / 1024)
    v >= 10 -> "%.0f MB".format(v)
    else -> "%.1f MB".format(v)
}

// ---------- Equalizador ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelaEqualizador(ajustes: Ajustes, info: InfoEq?, sessaoAudio: Int, aoVoltar: () -> Unit, aoMudar: ((Ajustes) -> Ajustes) -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Titulo("Equalizador")
        Grupo("Geral") {
            Interruptor("Usar equalizador", "Ajusta graves, médios e agudos do som", ajustes.eqLigado) { v -> aoMudar { it.copy(eqLigado = v) } }
        }
        if (info == null) {
            Nota("Toque uma música para ver as bandas.")
        } else {
            val salvas = ajustes.eqBandas.split(',').mapNotNull { it.trim().toIntOrNull() }
            val atuais = if (salvas.size == info.frequenciasHz.size) salvas
            else Equalizador.ganhos(ajustes.eqPredefinicao, info.frequenciasHz, info.minMb, info.maxMb)
            val bandas = remember { mutableStateListOf<Int>() }
            LaunchedEffect(atuais) { bandas.clear(); bandas.addAll(atuais) }
            Grupo("Predefinições") {
                FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (Equalizador.predefinicoes.keys + "Personalizado").forEach { nome ->
                        FilterChip(
                            selected = ajustes.eqPredefinicao == nome,
                            onClick = { if (nome != "Personalizado") aoMudar { it.copy(eqPredefinicao = nome, eqBandas = "", eqLigado = true) } },
                            enabled = nome != "Personalizado" || ajustes.eqPredefinicao == nome,
                            label = { Text(nome) }, modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            Grupo("Curva") {
                GraficoEq(
                    bandas, info,
                    aoSoltar = { aoMudar { it.copy(eqBandas = bandas.joinToString(","), eqPredefinicao = "Personalizado", eqLigado = true) } },
                )
            }
            var fino by remember { mutableStateOf(false) }
            TextButton(onClick = { fino = !fino }, Modifier.padding(start = 12.dp, top = 4.dp).heightIn(min = 48.dp)) {
                Text(if (fino) "Esconder ajuste fino" else "Ajuste fino")
            }
            if (fino) Grupo("Bandas") {
                bandas.forEachIndexed { i, mb ->
                    val hz = info.frequenciasHz.getOrElse(i) { 0 }
                    val rotulo = if (hz >= 1000) "${"%.1f".format(hz / 1000f).removeSuffix(",0").removeSuffix(".0")} kHz" else "$hz Hz"
                    val db = "%+.1f dB".format(mb / 100f)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(rotulo, Modifier.widthIn(min = 64.dp), style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = mb.toFloat(), valueRange = info.minMb.toFloat()..info.maxMb.toFloat(),
                            onValueChange = { bandas[i] = it.toInt() },
                            onValueChangeFinished = { aoMudar { it.copy(eqBandas = bandas.joinToString(","), eqPredefinicao = "Personalizado", eqLigado = true) } },
                            modifier = Modifier.weight(1f).semantics { contentDescription = "Banda de $rotulo"; stateDescription = db },
                        )
                        Text(db, Modifier.widthIn(min = 72.dp).padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (info.temGrave) Grupo("Reforço de grave") {
                var forca by remember(ajustes.eqGrave) { mutableFloatStateOf(ajustes.eqGrave.toFloat()) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Slider(
                        value = forca, valueRange = 0f..1000f, onValueChange = { forca = it },
                        onValueChangeFinished = { aoMudar { it.copy(eqGrave = forca.toInt(), eqLigado = true) } },
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Reforço de grave"; stateDescription = "${(forca / 10).toInt()}%" },
                    )
                    Text("${(forca / 10).toInt()}%", Modifier.widthIn(min = 56.dp).padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Grupo("Do sistema") {
            LinhaAcao("Equalizador do aparelho", "", "Abrir") {
                val i = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
                    .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessaoAudio)
                    .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, ctx.packageName)
                    .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                try { ctx.startActivity(i) } catch (_: ActivityNotFoundException) {
                    android.widget.Toast.makeText(ctx, "Nenhum equalizador do sistema neste aparelho.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

private fun rotuloHz(hz: Int) = if (hz >= 1000) "${"%.1f".format(hz / 1000f).removeSuffix(",0").removeSuffix(".0")}k" else "$hz"

/**
 * Equalizador em gráfico: a curva passa pelos pontos de cada banda, e cada ponto se arrasta para cima
 * ou para baixo. Perto do zero o ponto gruda no zero. As barras do ajuste fino continuam para leitores de tela.
 */
@Composable
private fun GraficoEq(bandas: MutableList<Int>, info: InfoEq, aoSoltar: () -> Unit) {
    val n = bandas.size
    if (n == 0) return
    val cor = MaterialTheme.colorScheme.primary
    val linha = MaterialTheme.colorScheme.outlineVariant
    val texto = MaterialTheme.colorScheme.onSurfaceVariant
    val medidor = rememberTextMeasurer()
    val estilo = MaterialTheme.typography.labelSmall.copy(color = texto)
    val estiloValor = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
    val vibrar = LocalHapticFeedback.current
    var arrastando by remember { mutableIntStateOf(-1) }
    // A curva anima ao trocar de predefinição; ao arrastar, segue o dedo sem atraso.
    val animados = (0 until n).map { i ->
        key(i) {
            animateFloatAsState(
                bandas.getOrElse(i) { 0 }.toFloat(),
                if (arrastando >= 0) snap() else spring(dampingRatio = .7f, stiffness = 300f), label = "banda$i",
            ).value
        }
    }
    val min = info.minMb.toFloat(); val max = info.maxMb.toFloat()
    val margemX = with(LocalDensity.current) { 28.dp.toPx() }
    val topo = with(LocalDensity.current) { 16.dp.toPx() }
    val baixo = with(LocalDensity.current) { 26.dp.toPx() }
    fun xDe(i: Int, w: Float) = if (n == 1) w / 2 else margemX + (w - 2 * margemX) * i / (n - 1)
    fun valorDe(y: Float, h: Float): Int {
        val util = h - topo - baixo
        val v = max - (y - topo) / util * (max - min)
        val c = v.coerceIn(min, max).toInt()
        return if (kotlin.math.abs(c) < (max - min) * .03f) 0 else c
    }
    fun mais(o: Offset, w: Float) = (0 until n).minBy { kotlin.math.abs(xDe(it, w) - o.x) }
    fun mudar(i: Int, v: Int) {
        if ((bandas[i] == 0) != (v == 0)) vibrar.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        bandas[i] = v
    }
    Canvas(
        Modifier.fillMaxWidth().height(240.dp).padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics { contentDescription = "Curva do equalizador: " + bandas.indices.joinToString { "${rotuloHz(info.frequenciasHz.getOrElse(it) { 0 })} Hz ${"%+.1f".format(bandas[it] / 100f)} dB" } }
            .pointerInput(n, min, max) {
                // Só pega o toque que começa perto de um ponto; fora disso a tela rola normalmente.
                awaitEachGesture {
                    val toque = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat(); val h = size.height.toFloat()
                    val util = h - topo - baixo
                    val i = mais(toque.position, w)
                    val y = topo + (max - bandas[i]) / (max - min) * util
                    val perto = kotlin.math.abs(xDe(i, w) - toque.position.x) < 28.dp.toPx() && kotlin.math.abs(y - toque.position.y) < 32.dp.toPx()
                    if (!perto) return@awaitEachGesture
                    toque.consume()
                    arrastando = i
                    while (true) {
                        val ev = awaitPointerEvent()
                        val m = ev.changes.firstOrNull { it.id == toque.id } ?: break
                        if (!m.pressed) break
                        m.consume()
                        mudar(i, valorDe(m.position.y, h))
                    }
                    arrastando = -1
                    aoSoltar()
                }
            },
    ) {
        val w = size.width; val h = size.height
        val util = h - topo - baixo
        fun yDe(v: Float) = topo + (max - v) / (max - min) * util
        // Linhas de referência: máximo, metade, zero, metade e mínimo.
        listOf(max, max / 2, 0f, min / 2, min).forEach { v ->
            drawLine(if (v == 0f) linha.copy(alpha = 1f) else linha.copy(alpha = .5f), Offset(0f, yDe(v)), Offset(w, yDe(v)), strokeWidth = if (v == 0f) 2f else 1f)
        }
        val pontos = (0 until n).map { Offset(xDe(it, w), yDe(animados[it])) }
        // Curva suave: cada trecho é uma Bézier com as alças na horizontal, sem passar do ponto.
        val curva = Path().apply {
            moveTo(0f, pontos.first().y); lineTo(pontos.first().x, pontos.first().y)
            for (k in 1 until pontos.size) {
                val a = pontos[k - 1]; val b = pontos[k]; val mx = (a.x + b.x) / 2
                cubicTo(mx, a.y, mx, b.y, b.x, b.y)
            }
            lineTo(w, pontos.last().y)
        }
        val area = Path().apply { addPath(curva); lineTo(w, yDe(0f)); lineTo(0f, yDe(0f)); close() }
        drawPath(area, Brush.verticalGradient(listOf(cor.copy(alpha = .28f), cor.copy(alpha = .04f)), startY = topo, endY = topo + util))
        drawPath(curva, cor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        pontos.forEachIndexed { i, p ->
            val ativo = i == arrastando
            drawCircle(cor, if (ativo) 12.dp.toPx() else 9.dp.toPx(), p)
            drawCircle(Color.White.copy(alpha = .9f), if (ativo) 5.dp.toPx() else 3.5.dp.toPx(), p)
            val f = medidor.measure(rotuloHz(info.frequenciasHz.getOrElse(i) { 0 }), estilo)
            drawText(f, topLeft = Offset(p.x - f.size.width / 2, h - f.size.height))
            if (ativo) {
                val t = medidor.measure("%+.1f dB".format(bandas[i] / 100f), estiloValor)
                val caixa = Size(t.size.width + 16.dp.toPx(), t.size.height + 8.dp.toPx())
                val cx = (p.x - caixa.width / 2).coerceIn(0f, w - caixa.width)
                val cy = (p.y - caixa.height - 18.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(cor, Offset(cx, cy), caixa, CornerRadius(caixa.height / 2))
                drawText(t, topLeft = Offset(cx + 8.dp.toPx(), cy + 4.dp.toPx()))
            }
        }
        val dbMax = medidor.measure("+${(max / 100).toInt()}", estilo)
        drawText(dbMax, topLeft = Offset(0f, yDe(max) - dbMax.size.height - 1f))
        val dbMin = medidor.measure("${(min / 100).toInt()}", estilo)
        drawText(dbMin, topLeft = Offset(0f, yDe(min) - dbMin.size.height - 1f))
    }
}

// ---------- Armazenamento ----------

class EspacoUsado(val cacheMb: Float, val letrasMb: Float, val downloadsMb: Float)

@Composable
fun TelaArmazenamento(
    ajustes: Ajustes, espaco: EspacoUsado?, aoVoltar: () -> Unit, aoMudar: ((Ajustes) -> Ajustes) -> Unit,
    aoLimparCache: () -> Unit, aoLimparLetras: () -> Unit, aoVerDownloads: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Titulo("Armazenamento")
        Grupo("Músicas tocadas") {
            LinhaAcao(
                "Áudio guardado", if (espaco == null) "Calculando…" else "${mb(espaco.cacheMb)} de ${if (ajustes.limiteCacheMb > 0) mb(ajustes.limiteCacheMb.toFloat()) else "0 MB"}",
                "Limpar", (espaco?.cacheMb ?: 0f) > 0.05f, aoLimparCache,
            )
        }
        Nota("Músicas guardadas tocam de novo sem gastar dados.")
        Grupo("Limite") {
            listOf(0 to "Não guardar", 512 to "512 MB", 1024 to "1 GB", 2048 to "2 GB", 4096 to "4 GB").forEach { (v, r) ->
                Opcao(r, "", ajustes.limiteCacheMb == v) { aoMudar { it.copy(limiteCacheMb = v) } }
            }
        }
        Grupo("Downloads") {
            Interruptor("Baixar só no Wi-Fi", "Em dados móveis ou rede com limite, o download não começa", ajustes.baixarSoWifi) { v -> aoMudar { it.copy(baixarSoWifi = v) } }
            Interruptor("Baixar as curtidas", "Sozinho, só no Wi-Fi e com a conta conectada. Cada música ocupa uns 4 MB", ajustes.baixarCurtidas) { v -> aoMudar { it.copy(baixarCurtidas = v) } }
        }
        Grupo("Outros") {
            LinhaAcao("Letras guardadas", if (espaco == null) "Calculando…" else mb(espaco.letrasMb), "Limpar", (espaco?.letrasMb ?: 0f) > 0.005f, aoLimparLetras)
            LinhaAcao("Downloads", if (espaco == null) "Calculando…" else mb(espaco.downloadsMb), "Ver", true, aoVerDownloads)
        }
    }
}

// ---------- Histórico e privacidade ----------

@Composable
fun TelaPrivacidade(
    ajustes: Ajustes, audicoes: Int, buscas: Int, aoVoltar: () -> Unit, aoMudar: ((Ajustes) -> Ajustes) -> Unit,
    aoVerHistorico: () -> Unit, aoVerEstatisticas: () -> Unit, aoLimparHistorico: () -> Unit, aoLimparBuscas: () -> Unit,
) {
    var confirmar by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Titulo("Histórico e privacidade")
        Grupo("Histórico") {
            Interruptor("Pausar o histórico", "Não guarda o que você ouvir. Estatísticas e Descobrir param de aprender", ajustes.historicoPausado) { v -> aoMudar { it.copy(historicoPausado = v) } }
            LinhaAcao("Ver o histórico", if (audicoes == 1) "1 música ouvida" else "$audicoes músicas ouvidas", "Abrir", true, aoVerHistorico)
            LinhaAcao("Estatísticas", "Mais ouvidas e retrospectiva", "Abrir", true, aoVerEstatisticas)
            LinhaAcao("Apagar o histórico", "", "Apagar", audicoes > 0) { confirmar = true }
        }
        Grupo("Busca") {
            LinhaAcao("Apagar as buscas recentes", if (buscas == 1) "1 busca guardada" else "$buscas buscas guardadas", "Apagar", buscas > 0, aoLimparBuscas)
        }
    }
    if (confirmar) AlertDialog(
        onDismissRequest = { confirmar = false },
        confirmButton = { TextButton(onClick = { confirmar = false; aoLimparHistorico() }) { Text("Apagar") } },
        dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        title = { Text("Apagar o histórico?") },
        text = { Text("As estatísticas também zeram. Não dá para desfazer, a não ser que você tenha um backup.") },
    )
}

// ---------- Backup ----------

@Composable
fun TelaBackup(aoVoltar: () -> Unit, aoSalvar: (android.net.Uri) -> Unit, aoRestaurar: (android.net.Uri) -> Unit) {
    val salvar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(aoSalvar) }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(aoRestaurar) }
    var confirmar by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Titulo("Backup e restauração")
        Nota("Leva as playlists do app, o histórico, as buscas e os ajustes. Downloads e login ficam de fora.")
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { salvar.launch("kiri-backup-" + SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) + ".json") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text("Salvar backup") }
            OutlinedButton(onClick = { confirmar = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Restaurar de um arquivo") }
        }
    }
    if (confirmar) AlertDialog(
        onDismissRequest = { confirmar = false },
        confirmButton = { TextButton(onClick = { confirmar = false; abrir.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) { Text("Escolher arquivo") } },
        dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        title = { Text("Restaurar backup?") },
        text = { Text("Os ajustes atuais serão trocados pelos do arquivo.") },
    )
}
