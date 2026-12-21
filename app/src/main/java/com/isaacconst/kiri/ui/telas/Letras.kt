package com.isaacconst.kiri.ui.telas

import android.graphics.Bitmap
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.isaacconst.kiri.dados.LinhaLetra
import com.isaacconst.kiri.dados.Musica
import kotlinx.coroutines.launch
import com.isaacconst.kiri.InfoLetra
import com.isaacconst.kiri.dados.FonteLetra
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.style.LineBreak

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.EstadoTocador
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.ModoLetra
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.tempo
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign

/** Índice da linha cantada agora, já com o atraso que o usuário ajustou. */
private fun linhaAtual(estado: EstadoTocador): Int {
    val letra = estado.atual?.letra ?: return -1
    val pos = estado.posicaoMs + estado.atrasoLetraMs
    return letra.indexOfLast { it.inicioMs <= pos }
}

/** Quanto a linha cantada cresce (por escala, sem refazer o layout) e onde ela para na tela. */
private const val ESCALA_FOCO = 0.26f
private const val POSICAO_FOCO = 0.24f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TelaLetras(
    estado: EstadoTocador, ajustes: Ajustes, aoFechar: () -> Unit, aoTocarPausar: () -> Unit,
    aoBuscarMs: (Long) -> Unit, aoAtraso: (Long) -> Unit, aoMudarAjustes: ((Ajustes) -> Ajustes) -> Unit,
    info: InfoLetra? = null, aoTrocarFonte: (FonteLetra) -> Unit = {},
) {
    var opcoes by remember { mutableStateOf(false) }
    val musica = estado.atual ?: return
    val c = MaterialTheme.colorScheme
    var tamanho by rememberSaveable { mutableIntStateOf(1) }
    val escala = listOf(0.85f, 1f, 1.2f)[tamanho]
    val atual = linhaAtual(estado)
    val lista = rememberLazyListState()
    // Segurar uma linha começa a escolher trechos para compartilhar como imagem (até 4 linhas).
    val escolhidas = remember(musica.id) { mutableStateListOf<Int>() }
    var cartao by remember { mutableStateOf(false) }
    val atualAgora by rememberUpdatedState(atual)
    val escolhendo by rememberUpdatedState(escolhidas.isNotEmpty())
    val temLetra = musica.letra.isNotEmpty()

    // A rolagem não pula de linha em linha: a cada quadro a lista anda uma fração do que falta até a
    // linha cantada ficar na posição de foco, então o movimento é contínuo e desacelera sozinho.
    // Mexer na lista com o dedo pausa o acompanhamento por alguns segundos.
    LaunchedEffect(musica.id, temLetra) {
        if (!temLetra) return@LaunchedEffect
        var anterior = withFrameNanos { it }
        var pausaAte = 0L
        while (true) {
            val t = withFrameNanos { it }
            val dt = ((t - anterior) / 1_000_000_000f).coerceIn(0f, 0.1f)
            anterior = t
            if (lista.isScrollInProgress) { pausaAte = t + 3_500_000_000L; continue }
            if (t < pausaAte || escolhendo || atualAgora < 0) continue
            val dados = lista.layoutInfo
            val altura = dados.viewportSize.height
            if (altura <= 0) continue
            val alvo = altura * POSICAO_FOCO
            val item = dados.visibleItemsInfo.firstOrNull { it.index == atualAgora }
            if (item == null || abs(item.offset - alvo) > altura) {
                lista.scrollToItem(atualAgora, -alvo.roundToInt())
                continue
            }
            val falta = item.offset - alvo
            if (abs(falta) < 0.6f) continue
            lista.scrollBy(falta * (1f - exp(-dt / 0.22f)))
        }
    }

    Box(Modifier.fillMaxSize().background(c.surface)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().align(Alignment.TopCenter).widthIn(max = 640.dp)) {
            // Arrastar o cabeçalho para baixo também fecha a letra.
            var puxado by remember { mutableFloatStateOf(0f) }
            Column(
                Modifier.pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { if (puxado > 56.dp.toPx()) aoFechar(); puxado = 0f }, onDragCancel = { puxado = 0f }) { m, d -> m.consume(); puxado += d }
                },
            ) {
                Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = aoFechar) { Icon(Icons.Rounded.KeyboardArrowDown, "Voltar para a música") }
                    Spacer(Modifier.weight(1f))
                    SingleChoiceSegmentedButtonRow(Modifier.width(220.dp)) {
                        SegmentedButton(false, aoFechar, SegmentedButtonDefaults.itemShape(0, 2), icon = {}, label = { Text("Música") })
                        SegmentedButton(true, {}, SegmentedButtonDefaults.itemShape(1, 2), icon = {}, label = { Text("Letra") })
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { opcoes = true }) { Icon(Icons.Rounded.Tune, "Opções da letra") }
                }
                Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Capa(musica, Modifier.size(44.dp), RoundedCornerShape(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(musica.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(musica.artista, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalIconButton(onClick = aoTocarPausar, Modifier.size(48.dp)) {
                        Icon(if (estado.tocando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (estado.tocando) "Pausar" else "Tocar")
                    }
                }
                LinearProgressIndicator(
                    progress = { estado.progresso }, Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = c.primary, trackColor = c.surfaceContainerHighest, gapSize = 0.dp, drawStopIndicator = {},
                )
            }
            if (escolhidas.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (escolhidas.size == 1) "1 linha" else "${escolhidas.size} linhas", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { escolhidas.clear() }, Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
                Button(onClick = { cartao = true }, Modifier.heightIn(min = 48.dp)) { Icon(Icons.Rounded.Share, null, Modifier.size(18.dp)); Text("Compartilhar", Modifier.padding(start = 6.dp)) }
            }
            if (musica.letra.isEmpty() && info?.buscando == true) {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Text("Procurando a letra", Modifier.padding(top = 12.dp), color = c.onSurfaceVariant)
                    }
                }
            } else if (musica.letra.isEmpty()) {
                Vazio("Sem letra sincronizada", "Nenhuma letra sincronizada encontrada para esta música.")
            } else BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val folgaInferior = maxHeight * 0.62f
                LazyColumn(
                    state = lista, modifier = Modifier.fillMaxSize(),
                    // A direita fica livre para a linha cantada crescer sem passar da borda.
                    contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 18.dp, bottom = folgaInferior),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    itemsIndexed(musica.letra, key = { i, _ -> i }) { i, l ->
                        val agora = i == atual
                        val passou = i < atual
                        // Um só valor guia tamanho e cor, então só a linha que muda de estado é redesenhada.
                        val foco by animateFloatAsState(if (agora) 1f else 0f, tween(320, easing = EaseOutCubic), label = "foco")
                        val romajiGrande = ajustes.modoLetra == ModoLetra.RomajiGrande
                        // Sem romaji (letras de fora ainda não convertidas), o texto original vira a linha grande.
                        val grande = if (romajiGrande) l.romaji.ifBlank { l.kana } else l.kana
                        val pequeno = when {
                            l.romaji.isBlank() -> ""
                            romajiGrande -> l.kana
                            else -> l.romaji
                        }
                        val marcada = i in escolhidas
                        val apagada = if (passou) 0.72f else 1f
                        val corPrincipal = lerp(c.onSurfaceVariant, c.onSurface, foco).copy(alpha = apagada + (1f - apagada) * foco)
                        val corApoio = lerp(c.onSurfaceVariant, c.primary, foco).copy(alpha = apagada + (1f - apagada) * foco)
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(end = (maxWidth - 52.dp) * (ESCALA_FOCO / (1f + ESCALA_FOCO)))
                                .graphicsLayer {
                                    val k = 1f + ESCALA_FOCO * foco
                                    scaleX = k; scaleY = k; transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .then(if (marcada) Modifier.clip(RoundedCornerShape(16.dp)).background(c.secondaryContainer) else Modifier)
                                .combinedClickable(
                                    interactionSource = null, indication = null,
                                    onLongClick = { if (marcada) escolhidas.remove(i) else if (escolhidas.size < 4) escolhidas.add(i) },
                                    onLongClickLabel = "Escolher para compartilhar",
                                ) {
                                    when {
                                        escolhidas.isEmpty() -> aoBuscarMs(l.inicioMs)
                                        marcada -> escolhidas.remove(i)
                                        escolhidas.size < 4 -> escolhidas.add(i)
                                    }
                                }
                                .padding(horizontal = if (marcada) 10.dp else 0.dp, vertical = if (marcada) 6.dp else 0.dp),
                        ) {
                            if (pequeno.isNotEmpty()) Text(pequeno, fontSize = 14.sp * escala, color = corApoio, fontWeight = FontWeight.Medium)
                            Text(
                                grande, fontSize = 25.sp * escala, lineHeight = 30.sp * escala,
                                fontWeight = FontWeight.Bold, color = corPrincipal, letterSpacing = (-0.3).sp,
                                // Japonês não tem espaço: quebra por frase para não partir palavras no meio.
                                style = LocalTextStyle.current.copy(lineBreak = LineBreak(LineBreak.Strategy.Balanced, LineBreak.Strictness.Strict, LineBreak.WordBreak.Phrase)),
                                modifier = Modifier.padding(top = 2.dp),
                            )
                            if (ajustes.traducao && l.traducao.isNotBlank()) Text(l.traducao, Modifier.padding(top = 6.dp), fontSize = 14.sp * escala, color = c.onSurfaceVariant)
                        }
                    }
                    item { Text(musica.fonteLetra, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp)) }
                }
            }
        }
        if (opcoes) OpcoesLetra(
            ajustes, info, japones = musica.letra.any { it.romaji.isNotBlank() }, tamanho = tamanho, atrasoMs = estado.atrasoLetraMs,
            aoTamanho = { tamanho = it }, aoMudarAjustes = aoMudarAjustes, aoTrocarFonte = aoTrocarFonte, aoAtraso = aoAtraso, aoFechar = { opcoes = false },
        )
        if (cartao) FolhaCartaoLetra(musica, escolhidas.sorted().mapNotNull { musica.letra.getOrNull(it) }, ajustes, aoFechar = { cartao = false; escolhidas.clear() })
    }
}

/** Tudo o que muda na letra, num lugar só: escrita, tradução, fonte, sincronia e tamanho. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpcoesLetra(
    ajustes: Ajustes, info: InfoLetra?, japones: Boolean, tamanho: Int, atrasoMs: Long,
    aoTamanho: (Int) -> Unit, aoMudarAjustes: ((Ajustes) -> Ajustes) -> Unit, aoTrocarFonte: (FonteLetra) -> Unit, aoAtraso: (Long) -> Unit, aoFechar: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = aoFechar) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("Letra", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            // Só músicas em japonês têm romaji: nas outras esta escolha nem aparece.
            if (japones) Secao("Texto grande") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ModoLetra.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = ajustes.modoLetra == m, onClick = { aoMudarAjustes { it.copy(modoLetra = m) } },
                            shape = SegmentedButtonDefaults.itemShape(i, ModoLetra.entries.size), modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(m.rotulo) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().toggleable(ajustes.traducao, role = Role.Switch) { v -> aoMudarAjustes { it.copy(traducao = v) } }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (info?.traduzindo == true) "Tradução (traduzindo)" else "Tradução em português", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Switch(ajustes.traducao, null)
            }
            Secao("Tamanho") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Pequeno", "Médio", "Grande").forEachIndexed { i, nome ->
                        SegmentedButton(selected = tamanho == i, onClick = { aoTamanho(i) }, shape = SegmentedButtonDefaults.itemShape(i, 3), modifier = Modifier.heightIn(min = 48.dp)) { Text(nome) }
                    }
                }
            }
            Secao("Sincronia") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(onClick = { aoAtraso(-100) }, Modifier.size(48.dp)) { Icon(Icons.Rounded.Remove, "Letra 0,1 s antes") }
                    Text(
                        if (atrasoMs == 0L) "No tempo certo" else "%+.1f s".format(atrasoMs / 1000f).replace('.', ','),
                        Modifier.widthIn(min = 130.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall,
                    )
                    FilledTonalIconButton(onClick = { aoAtraso(100) }, Modifier.size(48.dp)) { Icon(Icons.Rounded.Add, "Letra 0,1 s depois") }
                }
            }
            val fontes = info?.fontes.orEmpty()
            if (fontes.size > 1) Secao("De onde vem a letra") {
                Column {
                    fontes.forEach { f ->
                        Row(
                            Modifier.fillMaxWidth().selectable(f == info?.fonte, role = Role.RadioButton) { aoTrocarFonte(f) }.heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(f == info?.fonte, null, Modifier.padding(end = 12.dp))
                            Text(f.rotulo, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Secao(titulo: String, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        conteudo()
    }
}

/** Folha com o cartão das linhas escolhidas, em três cores, pronto para virar imagem. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolhaCartaoLetra(musica: Musica, linhas: List<LinhaLetra>, ajustes: Ajustes, aoFechar: () -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val estilos = listOf(c.primary to c.onPrimary, c.tertiaryContainer to c.onTertiaryContainer, c.surfaceContainerHighest to c.onSurface)
    var estilo by remember { mutableIntStateOf(0) }
    val camada = rememberGraphicsLayer()
    val escopo = rememberCoroutineScope()
    var gerando by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = aoFechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Box(Modifier.drawWithContent { camada.record { this@drawWithContent.drawContent() }; drawLayer(camada) }) {
                val (fundo, texto) = estilos[estilo]
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = fundo, contentColor = texto) {
                    Column(Modifier.padding(24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Capa(musica, Modifier.size(52.dp), RoundedCornerShape(14.dp))
                            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                Text(musica.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(musica.artista, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Column(Modifier.padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            linhas.forEach { l ->
                                Column {
                                    if (l.romaji.isNotBlank() && ajustes.modoLetra != ModoLetra.RomajiGrande) Text(l.romaji, style = MaterialTheme.typography.titleSmall, color = texto.copy(alpha = .85f))
                                    Text(
                                        if (ajustes.modoLetra == ModoLetra.RomajiGrande) l.romaji.ifBlank { l.kana } else l.kana,
                                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
                                    )
                                    if (ajustes.modoLetra == ModoLetra.RomajiGrande && l.romaji.isNotBlank()) Text(l.kana, style = MaterialTheme.typography.titleSmall, color = texto.copy(alpha = .85f))
                                    if (ajustes.traducao && l.traducao.isNotBlank()) Text(l.traducao, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = texto.copy(alpha = .85f))
                                }
                            }
                        }
                        Text("Kiri Music", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Cor", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                estilos.forEachIndexed { k, (fundo, _) ->
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(fundo)
                            .then(if (k == estilo) Modifier.border(3.dp, c.onSurface, CircleShape) else Modifier.border(1.dp, c.outline, CircleShape))
                            .clickable(onClickLabel = "Usar esta cor") { estilo = k }
                            .semantics { selected = k == estilo; contentDescription = "Cor ${k + 1}" },
                    )
                }
            }
            Button(
                onClick = {
                    if (gerando) return@Button
                    gerando = true
                    escopo.launch {
                        runCatching { compartilharImagem(ctx, camada.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false), "Compartilhar letra", "letra.png") }
                        gerando = false
                    }
                },
                Modifier.padding(top = 16.dp).fillMaxWidth().heightIn(min = 52.dp),
            ) {
                if (gerando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = c.onPrimary)
                else { Icon(Icons.Rounded.Share, null); Text("Compartilhar imagem", Modifier.padding(start = 8.dp)) }
            }
        }
    }
}
