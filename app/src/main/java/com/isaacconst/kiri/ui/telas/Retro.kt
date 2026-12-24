package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.Textos
import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.ui.destaqueSobre
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import android.content.ClipData
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlin.math.floor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import com.isaacconst.kiri.ui.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.isaacconst.kiri.dados.Armazem
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.Retro
import com.isaacconst.kiri.dados.comparar
import com.isaacconst.kiri.ui.Capa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.util.Calendar
import com.isaacconst.kiri.ui.nomeDaMusica

private enum class TipoRetro(private val pt: String) { Ano(txt("Ano")), Mes(txt("Mês")), Tudo(txt("Tudo"));

    val rotulo: String get() = tr(pt)
}

private val nomesMes = listOf(txt("janeiro"), txt("fevereiro"), txt("março"), txt("abril"), txt("maio"), txt("junho"), txt("julho"), txt("agosto"), txt("setembro"), txt("outubro"), txt("novembro"), txt("dezembro"))

private fun inicioMes(ano: Int, mes: Int): Long = Calendar.getInstance().apply { clear(); set(ano, mes, 1) }.timeInMillis

/** Período da retrospectiva: um ano inteiro, um mês ou tudo. */
private data class PeriodoRetro(val tipo: TipoRetro, val ano: Int = 0, val mes: Int = 0) {
    val inicio: Long get() = when (tipo) { TipoRetro.Ano -> inicioMes(ano, 0); TipoRetro.Mes -> inicioMes(ano, mes); TipoRetro.Tudo -> 0L }
    val fim: Long get() = when (tipo) {
        TipoRetro.Ano -> inicioMes(ano + 1, 0)
        TipoRetro.Mes -> if (mes == 11) inicioMes(ano + 1, 0) else inicioMes(ano, mes + 1)
        TipoRetro.Tudo -> Long.MAX_VALUE
    }
    val anterior: PeriodoRetro? get() = when (tipo) {
        TipoRetro.Ano -> PeriodoRetro(TipoRetro.Ano, ano - 1)
        TipoRetro.Mes -> if (mes == 0) PeriodoRetro(TipoRetro.Mes, ano - 1, 11) else PeriodoRetro(TipoRetro.Mes, ano, mes - 1)
        TipoRetro.Tudo -> null
    }
    val rotulo: String get() = when (tipo) { TipoRetro.Ano -> "$ano"; TipoRetro.Mes -> tr("{0} de {1}", tr(nomesMes[mes]).replaceFirstChar { it.uppercase() }, ano); TipoRetro.Tudo -> tr("Desde o começo") }
    val curto: String get() = when (tipo) { TipoRetro.Ano -> "$ano"; TipoRetro.Mes -> "${tr(nomesMes[mes]).take(3)} $ano"; TipoRetro.Tudo -> tr("Tudo") }
    val serie: Retro.Companion.Serie get() = when (tipo) { TipoRetro.Ano -> Retro.Companion.Serie.Meses; TipoRetro.Mes -> Retro.Companion.Serie.Dias; TipoRetro.Tudo -> Retro.Companion.Serie.Anos }

    fun calcular(h: List<Armazem.Audicao>, nome: String) =
        Retro.calcular(h, inicio, nome, rotulo, fim, serie, anterior?.inicio, anterior?.let { if (it.tipo == TipoRetro.Mes) tr(nomesMes[it.mes]) else it.rotulo })
}

/** Uma tela com fundo próprio pede ícones de sistema claros (true) ou escuros (false); null segue o tema. */
internal val iconesDoSistema = mutableStateOf<Boolean?>(null)

private enum class Pagina { Abertura, Minutos, Grafico, Artista, Musica, Descobertas, Jeito, Resumo }

private val diasSemana = listOf("", txt("domingo"), txt("segunda"), txt("terça"), txt("quarta"), txt("quinta"), txt("sexta"), txt("sábado"))

private fun numero(n: Long) = NumberFormat.getIntegerInstance(Textos.locale).format(n)

/** Cores de cada página: fundo e texto do mesmo par do tema, para o contraste ficar certo. */
@Composable
private fun coresPagina(i: Int): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (i % 4) {
        0 -> c.primaryContainer to c.onPrimaryContainer
        1 -> c.tertiaryContainer to c.onTertiaryContainer
        2 -> c.secondaryContainer to c.onSecondaryContainer
        else -> c.surfaceContainerHighest to c.onSurface
    }
}

/** Entra subindo e crescendo quando a página fica na tela, um item depois do outro, sem mexer no layout. */
@Composable
private fun Modifier.surgir(ativo: Boolean, ordem: Int): Modifier {
    val t = remember { Animatable(0f) }
    LaunchedEffect(ativo) {
        if (ativo) { t.snapTo(0f); delay(120L + ordem * 140L); t.animateTo(1f, spring(dampingRatio = .72f, stiffness = 170f)) } else t.snapTo(0f)
    }
    return graphicsLayer {
        alpha = t.value.coerceIn(0f, 1f)
        translationY = (1f - t.value) * 56.dp.toPx()
        val e = .88f + .12f * t.value
        scaleX = e; scaleY = e
    }
}

/** Número que conta de zero até o valor quando a página aparece. */
@Composable
private fun contar(alvo: Long, ativo: Boolean): Long {
    val a = remember { Animatable(0f) }
    LaunchedEffect(ativo, alvo) {
        if (ativo) { a.snapTo(0f); delay(350); a.animateTo(alvo.toFloat(), tween(1500, easing = FastOutSlowInEasing)) } else a.snapTo(0f)
    }
    return a.value.toLong()
}

/** Retrospectiva em páginas, como stories: avança sozinha, toque nos lados para voltar ou seguir, segure para pausar. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TelaRetro(
    historico: List<Armazem.Audicao>,
    nome: String,
    aoVoltar: () -> Unit,
    aoTocar: (List<Musica>, String) -> Unit,
    aoCodigoAmigo: (String) -> Boolean,
) {
    val c = remember { Calendar.getInstance() }
    // Anos e meses que têm músicas ouvidas, do mais novo para o mais antigo.
    val anos = remember(historico) { historico.map { c.timeInMillis = it.em; c.get(Calendar.YEAR) }.distinct().sortedDescending() }
    val meses = remember(historico) {
        historico.map { c.timeInMillis = it.em; c.get(Calendar.YEAR) to c.get(Calendar.MONTH) }.distinct().sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
    }
    var periodo by remember {
        val agora = Calendar.getInstance()
        mutableStateOf(
            when {
                agora.get(Calendar.YEAR) in anos -> PeriodoRetro(TipoRetro.Ano, agora.get(Calendar.YEAR))
                meses.isNotEmpty() -> PeriodoRetro(TipoRetro.Mes, meses.first().first, meses.first().second)
                else -> PeriodoRetro(TipoRetro.Tudo)
            },
        )
    }
    val retro = remember(historico, periodo) { periodo.calcular(historico, nome) }
    val paginas = remember(retro) {
        if (retro == null) listOf(Pagina.Abertura) else buildList {
            add(Pagina.Abertura); add(Pagina.Minutos)
            if (retro.serie.count { it.second > 0 } > 1) add(Pagina.Grafico)
            add(Pagina.Artista); add(Pagina.Musica)
            if (retro.novosArtistas > 0) add(Pagina.Descobertas)
            add(Pagina.Jeito); add(Pagina.Resumo)
        }
    }
    val pager = rememberPagerState { paginas.size }
    val escopo = rememberCoroutineScope()
    var colando by remember { mutableStateOf(false) }
    var pausado by remember { mutableStateOf(false) }
    val progresso = remember { Animatable(0f) }
    val ultima = remember { intArrayOf(-1) }
    // Avanço automático: cada página fica 8 segundos, menos a abertura e o resumo.
    LaunchedEffect(pager.settledPage, pausado, paginas) {
        val pg = paginas.getOrNull(pager.settledPage) ?: return@LaunchedEffect
        if (ultima[0] != pager.settledPage) { ultima[0] = pager.settledPage; progresso.snapTo(0f) }
        if (pg == Pagina.Abertura || pg == Pagina.Resumo) { progresso.snapTo(1f); return@LaunchedEffect }
        if (pausado) return@LaunchedEffect
        progresso.animateTo(1f, tween(((1f - progresso.value) * 8_000).toInt(), easing = LinearEasing))
        pager.animateScrollToPage(pager.settledPage + 1)
    }
    val (fundoAtual, _) = coresPagina(pager.currentPage)
    // Os ícones do sistema acompanham o fundo da página, que não segue o tema claro ou escuro do app.
    val iconesClaros = fundoAtual.luminance() < .4f
    SideEffect { iconesDoSistema.value = iconesClaros }
    DisposableEffect(Unit) { onDispose { iconesDoSistema.value = null } }
    Box(Modifier.fillMaxSize().background(fundoAtual)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { paginas.getOrElse(it) { Pagina.Abertura }.name }) { i ->
            val (fundo, texto) = coresPagina(i)
            val ativo = pager.settledPage == i
            val pg = paginas.getOrElse(i) { Pagina.Abertura }
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        // Na troca de página, a que sai encolhe e some um pouco.
                        val o = ((pager.currentPage - i) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                        alpha = 1f - o * .5f
                        val e = 1f - o * .1f
                        scaleX = e; scaleY = e
                    }
                    .background(fundo)
                    .pointerInput(pg) {
                        if (pg == Pagina.Resumo) return@pointerInput
                        detectTapGestures(
                            onPress = { pausado = true; tryAwaitRelease(); pausado = false },
                            onTap = { o ->
                                escopo.launch {
                                    if (o.x < size.width * .3f) pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0))
                                    else pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(paginas.lastIndex))
                                }
                            },
                        )
                    },
            ) {
                Decoracao(i, texto)
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 64.dp, start = 24.dp, end = 24.dp, bottom = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) {
                    when {
                        retro == null -> PaginaVazia(texto, fundo, periodo, anos, meses, ativo) { periodo = it }
                        pg == Pagina.Abertura -> PaginaAbertura(retro, texto, fundo, periodo, anos, meses, ativo, aoMudar = { periodo = it }) { escopo.launch { pager.animateScrollToPage(1) } }
                        pg == Pagina.Minutos -> PaginaMinutos(retro, texto, fundo, ativo)
                        pg == Pagina.Grafico -> PaginaGrafico(retro, periodo, texto, ativo)
                        pg == Pagina.Artista -> PaginaArtistas(retro, texto, ativo)
                        pg == Pagina.Musica -> PaginaMusicas(retro, texto, ativo) { aoTocar(retro.topMusicas.filter { it.videoId != null }.map { it.paraMusica() }, tr("Retrospectiva {0}", retro.periodo)) }
                        pg == Pagina.Descobertas -> PaginaDescobertas(retro, texto, ativo)
                        pg == Pagina.Jeito -> PaginaJeito(retro, texto, fundo, ativo)
                        else -> PaginaResumo(retro, texto, aoColar = { colando = true })
                    }
                }
            }
        }
        // Barrinhas no topo, como nos stories: a da página atual enche com o tempo.
        Row(Modifier.statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val (_, texto) = coresPagina(pager.currentPage)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(paginas.size) { n ->
                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(texto.copy(alpha = .25f))) {
                        val cheio = when { n < pager.currentPage -> 1f; n == pager.currentPage -> progresso.value; else -> 0f }
                        Box(Modifier.fillMaxHeight().fillMaxWidth(cheio).background(texto.copy(alpha = .9f)))
                    }
                }
            }
            IconButton(onClick = aoVoltar) { Icon(Icons.Rounded.Close, tr("Fechar"), tint = texto) }
        }
    }
    if (colando) DialogoCodigo(aoFechar = { colando = false }) { t -> aoCodigoAmigo(t).also { if (it) colando = false } }
}

/** Formas grandes e suaves ao fundo, girando devagar, diferentes em cada página. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoxScope.Decoracao(i: Int, cor: Color) {
    val formas = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny, MaterialShapes.Flower, MaterialShapes.SoftBurst, MaterialShapes.Clover4Leaf, MaterialShapes.Cookie12Sided)
    // Gira só 9 graus por segundo: 20 passos por segundo bastam, e cada quadro novo redesenha a janela inteira.
    val giro by rememberInfiniteTransition(label = "giro").animateFloat(0f, 360f, infiniteRepeatable(tween(40_000, easing = { floor(it * 800f) / 800f })), label = "angulo")
    Box(
        Modifier.align(if (i % 2 == 0) Alignment.TopEnd else Alignment.BottomStart).offset(x = if (i % 2 == 0) 90.dp else (-90).dp, y = if (i % 2 == 0) 40.dp else 60.dp)
            .size(300.dp).graphicsLayer { rotationZ = i * 23f + if (i % 2 == 0) giro else -giro }.background(cor.copy(alpha = .07f), formas[i % formas.size].toShape()),
    )
    Box(
        Modifier.align(if (i % 2 == 0) Alignment.BottomStart else Alignment.TopEnd).offset(x = if (i % 2 == 0) (-40).dp else 40.dp, y = if (i % 2 == 0) (-120).dp else 110.dp)
            .size(120.dp).graphicsLayer { rotationZ = -giro * 2 }.background(cor.copy(alpha = .06f), formas[(i + 3) % formas.size].toShape()),
    )
}

@Composable
private fun Rotulo(t: String, cor: Color, modifier: Modifier = Modifier) = Text(t, modifier, style = MaterialTheme.typography.titleLarge, color = cor.copy(alpha = .85f))

@Composable
private fun EscolhaPeriodo(atual: PeriodoRetro, cor: Color, fundo: Color, anos: List<Int>, meses: List<Pair<Int, Int>>, aoMudar: (PeriodoRetro) -> Unit) {
    @Composable
    fun Chip(sel: Boolean, texto: String, aoClicar: () -> Unit) = FilterChip(
        sel, aoClicar, label = { Text(texto) }, modifier = Modifier.heightIn(min = 44.dp),
        colors = FilterChipDefaults.filterChipColors(labelColor = cor, selectedContainerColor = cor, selectedLabelColor = fundo),
        border = FilterChipDefaults.filterChipBorder(true, sel, borderColor = cor.copy(alpha = .75f)),
    )
    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoRetro.entries.forEach { t ->
            Chip(t == atual.tipo, t.rotulo) {
                aoMudar(
                    when (t) {
                        TipoRetro.Ano -> PeriodoRetro(t, if (atual.tipo == TipoRetro.Mes) atual.ano else anos.firstOrNull() ?: 0)
                        TipoRetro.Mes -> meses.firstOrNull { atual.tipo == TipoRetro.Ano && it.first == atual.ano }?.let { PeriodoRetro(t, it.first, it.second) }
                            ?: meses.firstOrNull()?.let { PeriodoRetro(t, it.first, it.second) } ?: atual
                        TipoRetro.Tudo -> PeriodoRetro(t)
                    },
                )
            }
        }
    }
    val opcoes = when (atual.tipo) {
        TipoRetro.Ano -> anos.map { PeriodoRetro(TipoRetro.Ano, it) }
        TipoRetro.Mes -> meses.map { PeriodoRetro(TipoRetro.Mes, it.first, it.second) }
        TipoRetro.Tudo -> emptyList()
    }
    // A lista vai de ponta a ponta da tela, passando por cima da margem da página.
    if (opcoes.size > 1) LazyRow(
        Modifier.padding(top = 8.dp).fillMaxWidth().layout { m, c ->
            val extra = 24.dp.roundToPx()
            val p = m.measure(c.copy(minWidth = c.maxWidth + extra * 2, maxWidth = c.maxWidth + extra * 2))
            layout(c.maxWidth, p.height) { p.place(-extra, 0) }
        },
        contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(opcoes, key = { it.curto }) { o -> Chip(o == atual, o.curto) { aoMudar(o) } }
    }
}

@Composable
private fun PaginaVazia(cor: Color, fundo: Color, p: PeriodoRetro, anos: List<Int>, meses: List<Pair<Int, Int>>, ativo: Boolean, aoMudar: (PeriodoRetro) -> Unit) {
    Text(tr("Ainda não dá"), Modifier.surgir(ativo, 0), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = cor)
    Text(tr("Ouça algumas músicas e volte aqui."), Modifier.padding(top = 12.dp).surgir(ativo, 1), style = MaterialTheme.typography.titleMedium, color = cor)
    EscolhaPeriodo(p, cor, fundo, anos, meses, aoMudar)
}

@Composable
private fun PaginaAbertura(r: Retro, cor: Color, fundo: Color, p: PeriodoRetro, anos: List<Int>, meses: List<Pair<Int, Int>>, ativo: Boolean, aoMudar: (PeriodoRetro) -> Unit, aoComecar: () -> Unit) {
    Rotulo("Kiri Music", cor, Modifier.surgir(ativo, 0))
    Text(tr("Sua retrospectiva"), Modifier.surgir(ativo, 1), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black, color = cor, lineHeight = 52.sp)
    Text(r.periodo, Modifier.padding(top = 4.dp).surgir(ativo, 2), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Light, color = cor)
    Column(Modifier.surgir(ativo, 3)) { EscolhaPeriodo(p, cor, fundo, anos, meses, aoMudar) }
    Button(onClick = aoComecar, Modifier.padding(top = 28.dp).heightIn(min = 52.dp).surgir(ativo, 4)) { Text(tr("Começar"), style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun PaginaMinutos(r: Retro, cor: Color, fundo: Color, ativo: Boolean) {
    Rotulo(tr("Você ouviu"), cor, Modifier.surgir(ativo, 0))
    Text(
        numero(contar(r.minutos, ativo)), Modifier.surgir(ativo, 1),
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 88.sp, lineHeight = 92.sp), fontWeight = FontWeight.Black, color = cor,
    )
    Text(if (r.minutos == 1L) tr("minuto de música") else tr("minutos de música"), Modifier.surgir(ativo, 2), style = MaterialTheme.typography.headlineSmall, color = cor)
    val horas = r.minutos / 60
    Text(
        buildString {
            if (horas >= 1) append(if (horas == 1L) tr("São {0} hora, em ", numero(horas)) else tr("São {0} horas, em ", numero(horas))) else append(tr("Em "))
            append(if (r.audicoes == 1) tr("1 audição.") else tr("{0} audições.", numero(r.audicoes.toLong())))
        },
        Modifier.padding(top = 24.dp).surgir(ativo, 3), style = MaterialTheme.typography.titleMedium, color = cor,
    )
    val ant = r.minutosAnterior
    if (ant != null && r.rotuloAnterior != null) {
        val dif = ((r.minutos - ant) * 100 / ant).toInt()
        Surface(Modifier.padding(top = 20.dp).surgir(ativo, 4), shape = RoundedCornerShape(20.dp), color = cor, contentColor = fundo) {
            Text(
                when {
                    dif > 0 -> tr("{0}% a mais que em {1}", dif, r.rotuloAnterior)
                    dif < 0 -> tr("{0}% a menos que em {1}", -dif, r.rotuloAnterior)
                    else -> tr("O mesmo tanto que em {0}", r.rotuloAnterior)
                },
                Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Minutos por mês (ou por dia, ou por ano) em barras que crescem uma depois da outra. */
@Composable
private fun PaginaGrafico(r: Retro, p: PeriodoRetro, cor: Color, ativo: Boolean) {
    val maior = r.serie.indices.maxByOrNull { r.serie[it].second } ?: return
    val (nome, min) = r.serie[maior]
    Rotulo(
        when (p.tipo) { TipoRetro.Ano -> tr("Seu ano mês a mês"); TipoRetro.Mes -> tr("Seu mês dia a dia"); TipoRetro.Tudo -> tr("Ano a ano") },
        cor, Modifier.surgir(ativo, 0),
    )
    Text(
        when (p.tipo) {
            TipoRetro.Ano -> tr(nomesMes.getOrElse(maior) { nome }).replaceFirstChar { it.uppercase() } + tr(" foi o mais forte")
            TipoRetro.Mes -> tr("O dia {0} foi o mais forte", nome)
            TipoRetro.Tudo -> tr("{0} foi o ano mais forte", nome)
        },
        Modifier.surgir(ativo, 1), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = cor,
    )
    Text(tr("{0} minutos", numero(min)), Modifier.padding(top = 4.dp).surgir(ativo, 2), style = MaterialTheme.typography.titleMedium, color = cor)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(ativo) { if (ativo) { anim.snapTo(0f); delay(500); anim.animateTo(1f, tween(1600, easing = FastOutSlowInEasing)) } else anim.snapTo(0f) }
    val medidor = rememberTextMeasurer()
    val estilo = MaterialTheme.typography.labelSmall.copy(color = cor)
    val n = r.serie.size
    val topo = r.serie.maxOf { it.second }.coerceAtLeast(1)
    Canvas(Modifier.padding(top = 28.dp).fillMaxWidth().height(220.dp).semantics { contentDescription = r.serie.joinToString { tr("{0}: {1} minutos", it.first, it.second) } }) {
        val rotulos = 18.dp.toPx()
        val alto = size.height - rotulos
        val passo = size.width / n
        val larg = (passo * .62f).coerceAtMost(28.dp.toPx())
        r.serie.forEachIndexed { k, (rot, v) ->
            // Cada barra começa um pouco depois da anterior.
            val t = ((anim.value * (n + 6) - k) / 6f).coerceIn(0f, 1f)
            val h = (alto * v / topo * t).coerceAtLeast(if (v > 0) 3.dp.toPx() * t else 0f)
            val x = passo * k + (passo - larg) / 2
            drawRoundRect(cor.copy(alpha = if (k == maior) 1f else .4f), Offset(x, alto - h), Size(larg, h), CornerRadius(larg / 2.5f))
            val mostrar = when (p.tipo) { TipoRetro.Mes -> (k + 1) % 5 == 0 || k == 0; else -> true }
            if (mostrar) {
                val m = medidor.measure(rot, estilo)
                drawText(m, topLeft = Offset(passo * k + (passo - m.size.width) / 2, alto + 4.dp.toPx()))
            }
        }
    }
}

@Composable
private fun PaginaArtistas(r: Retro, cor: Color, ativo: Boolean) {
    val top = r.topArtistas.firstOrNull() ?: return
    Rotulo(tr("Seu artista nº 1"), cor, Modifier.surgir(ativo, 0))
    Capa(top.capaUrl, 0, Modifier.padding(vertical = 20.dp).size(180.dp).surgir(ativo, 1), CircleShape)
    Text(top.nome, Modifier.surgir(ativo, 2), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = cor)
    Text(if (top.vezes == 1) tr("Tocou 1 vez") else tr("Tocou {0} vezes", contar(top.vezes.toLong(), ativo)), Modifier.surgir(ativo, 3), style = MaterialTheme.typography.titleMedium, color = cor)
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        r.topArtistas.drop(1).take(4).forEachIndexed { n, a ->
            Row(Modifier.surgir(ativo, 4 + n), verticalAlignment = Alignment.CenterVertically) {
                Text("${n + 2}", Modifier.width(32.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cor)
                Capa(a.capaUrl, 0, Modifier.padding(end = 12.dp).size(40.dp), CircleShape)
                Text(a.nome, style = MaterialTheme.typography.titleMedium, color = cor)
            }
        }
    }
}

@Composable
private fun PaginaMusicas(r: Retro, cor: Color, ativo: Boolean, aoTocar: () -> Unit) {
    val top = r.topMusicas.firstOrNull() ?: return
    Rotulo(tr("A que mais tocou"), cor, Modifier.surgir(ativo, 0))
    Capa(top.capaUrl, 0, Modifier.padding(vertical = 20.dp).size(180.dp).surgir(ativo, 1), RoundedCornerShape(28.dp))
    Text(nomeDaMusica(top.titulo, top.artista), Modifier.surgir(ativo, 2), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = cor)
    Text("${top.artista} · " + (if (top.vezes == 1) tr("1 vez") else tr("{0} vezes", top.vezes)), Modifier.surgir(ativo, 3), style = MaterialTheme.typography.titleMedium, color = cor)
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        r.topMusicas.drop(1).take(4).forEachIndexed { n, m ->
            Row(Modifier.surgir(ativo, 4 + n), verticalAlignment = Alignment.CenterVertically) {
                Text("${n + 2}", Modifier.width(32.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cor)
                Column(Modifier.weight(1f)) {
                    Text(nomeDaMusica(m.titulo, m.artista), style = MaterialTheme.typography.titleMedium, color = cor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(m.artista, style = MaterialTheme.typography.bodyMedium, color = cor.copy(alpha = .8f))
                }
            }
        }
    }
    if (r.topMusicas.any { it.videoId != null }) FilledTonalButton(onClick = aoTocar, Modifier.padding(top = 24.dp).heightIn(min = 48.dp).surgir(ativo, 8)) {
        Icon(Icons.Rounded.PlayArrow, null); Text(tr("Tocar as favoritas"), Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun PaginaDescobertas(r: Retro, cor: Color, ativo: Boolean) {
    Rotulo(tr("Você conheceu"), cor, Modifier.surgir(ativo, 0))
    Text(numero(contar(r.novosArtistas.toLong(), ativo)), Modifier.surgir(ativo, 1), style = MaterialTheme.typography.displayLarge.copy(fontSize = 88.sp, lineHeight = 92.sp), fontWeight = FontWeight.Black, color = cor)
    Text(if (r.novosArtistas == 1) tr("artista novo") else tr("artistas novos"), Modifier.surgir(ativo, 2), style = MaterialTheme.typography.headlineSmall, color = cor)
    r.artistaNovo?.let { a ->
        Row(Modifier.padding(top = 28.dp).surgir(ativo, 3), verticalAlignment = Alignment.CenterVertically) {
            Capa(a.capaUrl, 0, Modifier.size(72.dp), CircleShape)
            Column(Modifier.padding(start = 16.dp)) {
                Text(tr("A maior descoberta"), style = MaterialTheme.typography.labelLarge, color = cor)
                Text(a.nome, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = cor)
                Text(if (a.vezes == 1) tr("Tocou 1 vez") else tr("Tocou {0} vezes", a.vezes), style = MaterialTheme.typography.bodyMedium, color = cor)
            }
        }
    }
}

@Composable
private fun PaginaJeito(r: Retro, cor: Color, fundo: Color, ativo: Boolean) {
    Rotulo(tr("Você ouve mais"), cor, Modifier.surgir(ativo, 0))
    Text(r.turno, Modifier.surgir(ativo, 1), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black, color = cor)
    Text(tr("Pico às {0}h, e o dia favorito é {1}.", r.horaPico, tr(diasSemana.getOrElse(r.diaPico) { "" })), Modifier.padding(top = 8.dp).surgir(ativo, 2), style = MaterialTheme.typography.titleMedium, color = cor)
    Surface(Modifier.padding(top = 28.dp).fillMaxWidth().surgir(ativo, 3), shape = RoundedCornerShape(28.dp), color = cor, contentColor = fundo) {
        Column(Modifier.padding(22.dp)) {
            Text(tr("Seu jeito de ouvir"), style = MaterialTheme.typography.labelLarge)
            Text(r.perfil.first, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text(r.perfil.second, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge)
        }
    }
    Text(
        tr("{0} músicas diferentes de {1} artistas.", numero(r.musicasDistintas.toLong()), numero(r.artistasDistintos.toLong())),
        Modifier.padding(top = 20.dp).surgir(ativo, 4), style = MaterialTheme.typography.titleMedium, color = cor,
    )
}

/** Último cartão: vira imagem para compartilhar e leva o código para comparar com amigos. */
@Composable
private fun PaginaResumo(r: Retro, cor: Color, aoColar: () -> Unit) {
    val ctx = LocalContext.current
    val camada = rememberGraphicsLayer()
    val escopo = rememberCoroutineScope()
    var gerando by remember { mutableStateOf(false) }
    Box(Modifier.drawWithContent { camada.record { this@drawWithContent.drawContent() }; drawLayer(camada) }) { CartaoResumo(r) }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                if (gerando) return@Button
                gerando = true
                escopo.launch {
                    runCatching {
                        val bmp = camada.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
                        compartilharImagem(ctx, bmp)
                    }
                    gerando = false
                }
            },
            Modifier.weight(1f).heightIn(min = 52.dp),
        ) {
            if (gerando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else { Icon(Icons.Rounded.Share, null); Text(tr("Compartilhar"), Modifier.padding(start = 8.dp)) }
        }
        FilledTonalButton(onClick = { convidar(ctx, r) }, Modifier.weight(1f).heightIn(min = 52.dp)) {
            Icon(Icons.Rounded.GroupAdd, null); Text(tr("Convidar"), Modifier.padding(start = 8.dp))
        }
    }
    OutlinedButton(
        onClick = aoColar, Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 52.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = cor), border = BorderStroke(1.dp, cor.copy(alpha = .75f)),
    ) {
        Icon(Icons.Rounded.ContentPaste, null); Text(tr("Comparar com o código de alguém"), Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun CartaoResumo(r: Retro) {
    val c = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = c.primary, contentColor = c.onPrimary) {
        Column(Modifier.padding(22.dp)) {
            Text(tr("Kiri Music · {0}", r.periodo), style = MaterialTheme.typography.labelLarge)
            Text(tr("Retrospectiva de {0}", r.nome), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Capa(r.topArtistas.firstOrNull()?.capaUrl ?: r.topMusicas.firstOrNull()?.capaUrl, 0, Modifier.padding(vertical = 16.dp).fillMaxWidth().aspectRatio(2f), RoundedCornerShape(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ListaResumo(tr("Artistas"), r.topArtistas.take(5).map { it.nome }, Modifier.weight(1f))
                ListaResumo(tr("Músicas"), r.topMusicas.take(5).map { nomeDaMusica(it.titulo, it.artista) }, Modifier.weight(1f))
            }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Minutos"), style = MaterialTheme.typography.labelLarge)
                    Text(numero(r.minutos), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                }
                Column(Modifier.weight(1f)) {
                    Text(tr("Jeito"), style = MaterialTheme.typography.labelLarge)
                    Text(r.perfil.first, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun ListaResumo(titulo: String, itens: List<String>, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelLarge)
        itens.forEachIndexed { n, t -> Text("${n + 1}  $t", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

internal suspend fun compartilharImagem(ctx: Context, bmp: Bitmap, titulo: String = tr("Compartilhar retrospectiva"), arquivoNome: String = "retrospectiva.png") {
    val arquivo = withContext(Dispatchers.IO) {
        File(ctx.cacheDir, "compartilhar").apply { mkdirs() }.let { File(it, arquivoNome) }.also { f -> f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".arquivos", arquivo)
    val envio = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri(null, uri) }
    ctx.startActivity(Intent.createChooser(envio, titulo))
}

private fun convidar(ctx: Context, r: Retro) {
    val texto = buildString {
        append(tr("Minha retrospectiva no Kiri Music: "))
        r.topArtistas.firstOrNull()?.let { append(tr("{0} no topo, ", it.nome)) }
        append(tr("{0} minutos ouvidos. ", numero(r.minutos)))
        append(tr("Compartilhe este texto com o Kiri (ou cole o código na retrospectiva) para ver o quanto a gente combina:\n\n"))
        append(r.codigo())
    }
    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto), tr("Chamar amigos")))
}

@Composable
private fun DialogoCodigo(aoFechar: () -> Unit, aoComparar: (String) -> Boolean) {
    var texto by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(tr("Código de amigo")) },
        text = {
            OutlinedTextField(
                texto, { texto = it; erro = false }, Modifier.fillMaxWidth(), label = { Text(tr("Cole aqui a mensagem ou o código")) },
                isError = erro, supportingText = if (erro) { { Text(tr("Esse código não abriu. Copie a mensagem inteira.")) } } else null, maxLines = 4,
            )
        },
        confirmButton = { TextButton(onClick = { erro = !aoComparar(texto) }, enabled = texto.isNotBlank()) { Text(tr("Comparar")) } },
        dismissButton = { TextButton(onClick = aoFechar) { Text(tr("Cancelar")) } },
    )
}

private fun frase(p: Int) = when {
    p >= 80 -> tr("Almas gêmeas musicais")
    p >= 60 -> tr("Combinam muito")
    p >= 40 -> tr("Bastante coisa em comum")
    p >= 20 -> tr("Dá para trocar playlists")
    else -> tr("Mundos diferentes")
}

/** Você e um amigo: quanto combinam, o que têm em comum e um mix dos dois. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelaAmigo(historico: List<Armazem.Audicao>, nome: String, amigo: Retro?, rodape: PaddingValues, aoVoltar: () -> Unit, aoTocar: (List<Musica>, String) -> Unit) {
    if (amigo == null) return
    val ctx = LocalContext.current
    val eu = remember(historico, Textos.atual) { Retro.calcular(historico, 0L, nome, tr("Desde o começo")) }
    val comp = remember(eu, amigo) { eu?.let { comparar(it, amigo) } }
    val c = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Voltar")) }
                Text(tr("Você e {0}", amigo.nome), Modifier.weight(1f).padding(start = 6.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        }
        if (eu == null || comp == null) {
            item { Text(tr("Ouça algumas músicas no Kiri para comparar."), Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant) }
            return@LazyColumn
        }
        item {
            val (destaque, sobreDestaque) = c.destaqueSobre(c.primaryContainer, c.onPrimaryContainer)
            Surface(Modifier.padding(16.dp).fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = c.primaryContainer, contentColor = c.onPrimaryContainer) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { comp.pontos / 100f }, modifier = Modifier.size(168.dp), strokeWidth = 14.dp, color = destaque, trackColor = c.onPrimaryContainer.copy(alpha = .12f))
                        Text("${comp.pontos}%", Modifier.semantics { contentDescription = tr("{0} por cento", comp.pontos) }, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
                    }
                    Text(frase(comp.pontos), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(tr("{0} min seus · {1} min de {2}", numero(eu.minutos), numero(amigo.minutos), amigo.nome), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    if (comp.mix.isNotEmpty()) Button(
                        onClick = { aoTocar(comp.mix, tr("Mix com {0}", amigo.nome)) }, modifier = Modifier.padding(top = 20.dp).heightIn(min = 52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = destaque, contentColor = sobreDestaque),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null); Text(tr("Tocar o mix de vocês"), Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        item {
            Text(tr("Artistas em comum"), Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (comp.artistas.isEmpty()) Text(tr("Nenhum ainda. Boa hora para trocar indicações."), Modifier.padding(horizontal = 20.dp), color = c.onSurfaceVariant)
            else FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                comp.artistas.forEach { a ->
                    Surface(shape = RoundedCornerShape(12.dp), color = c.secondaryContainer, contentColor = c.onSecondaryContainer) {
                        Text(a, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (comp.musicas.isNotEmpty()) item {
            Text(tr("Músicas em comum"), Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            comp.musicas.forEach { m -> Text("${nomeDaMusica(m.titulo, m.artista)} · ${m.artista}", Modifier.padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.bodyLarge) }
        }
        item {
            Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColunaTop(tr("Seu top"), eu.topArtistas.take(5).map { it.nome }, Modifier.weight(1f))
                ColunaTop(tr("Top de {0}", amigo.nome), amigo.topArtistas.take(5).map { it.nome }, Modifier.weight(1f))
            }
        }
        item {
            OutlinedButton(onClick = { convidar(ctx, eu) }, Modifier.padding(horizontal = 16.dp).fillMaxWidth().heightIn(min = 52.dp)) {
                Icon(Icons.Rounded.Share, null); Text(tr("Mandar o meu código"), Modifier.padding(start = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ColunaTop(titulo: String, nomes: List<String>, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 2)
            nomes.forEachIndexed { n, t -> Text("${n + 1}. $t", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** Cartão no Início que leva à retrospectiva. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CartaoRetro(aoAbrir: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Surface(onClick = aoAbrir, modifier = modifier.fillMaxWidth().widthIn(max = 640.dp), shape = RoundedCornerShape(28.dp), color = c.tertiaryContainer, contentColor = c.onTertiaryContainer) {
        Box {
            Box(Modifier.matchParentSize()) {
                Box(Modifier.align(Alignment.CenterEnd).offset(x = 30.dp).size(130.dp).rotate(18f).background(c.onTertiaryContainer.copy(alpha = .08f), MaterialShapes.Sunny.toShape()))
            }
            Column(Modifier.padding(20.dp)) {
                Text(tr("Sua retrospectiva {0}", Calendar.getInstance().get(Calendar.YEAR)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(tr("Favoritas, minutos e quem combina com você"), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
