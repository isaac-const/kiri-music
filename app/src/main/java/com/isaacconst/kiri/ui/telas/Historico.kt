package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.Textos
import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.ui.DeslizarParaFila
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.TextButton
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.ui.NumerosDaMusica
import com.isaacconst.kiri.dados.Armazem.Audicao
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.letras.Lrc
import com.isaacconst.kiri.ui.Capa
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import com.isaacconst.kiri.ui.nomeDaMusica


@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.segurarOuTocar(aoSegurar: (() -> Unit)?, aoTocar: () -> Unit) = combinedClickable(onLongClick = aoSegurar, onClick = aoTocar)

private fun inicioDoDia(ms: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ms; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun nomeDoDia(dia: Long): String {
    val hoje = inicioDoDia(System.currentTimeMillis())
    return when (dia) {
        hoje -> tr("Hoje")
        inicioDoDia(hoje - 3_600_000L) -> tr("Ontem")
        else -> SimpleDateFormat(tr("EEEE, d 'de' MMMM"), Textos.locale).format(Date(dia)).replaceFirstChar { it.uppercase() }
    }
}

private fun duracaoLonga(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 1 -> tr("menos de 1 min")
        min < 60 -> "$min min"
        else -> "${min / 60} h ${min % 60} min"
    }
}

@Composable
private fun Topo(titulo: String, aoVoltar: () -> Unit, acao: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Voltar")) }
        Text(titulo, Modifier.weight(1f).padding(start = 6.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        acao()
    }
}

/** Tudo o que tocou, separado por dia. */
@Composable
fun TelaHistorico(
    historico: List<Audicao>, atualId: String?, rodape: PaddingValues, aoVoltar: () -> Unit,
    aoTocar: (List<Musica>, Int) -> Unit, aoSegurar: (Musica) -> Unit, aoRemover: (Audicao) -> Unit, aoEstatisticas: () -> Unit,
) {
    val dias = remember(historico) { historico.groupBy { inicioDoDia(it.em) }.toList() }
    val hora = remember(Textos.locale) { SimpleDateFormat("HH:mm", Textos.locale) }
    Column(Modifier.fillMaxSize()) {
        Topo(tr("Histórico"), aoVoltar) { IconButton(onClick = aoEstatisticas) { Icon(Icons.Rounded.BarChart, tr("Estatísticas")) } }
        if (historico.isEmpty()) {
            Text(
                tr("Nada por aqui ainda."),
                Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        LazyColumn(contentPadding = rodape) {
            dias.forEach { (dia, lista) ->
                item(key = "dia-$dia") {
                    Text(
                        "${nomeDoDia(dia)} · ${duracaoLonga(lista.sumOf { it.ouvidoMs })}",
                        Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                    )
                }
                itemsIndexed(lista, key = { _, a -> "${a.musica.id}@${a.em}" }) { i, a ->
                    val m = a.musica
                    DeslizarParaFila(m) {
                        ListItem(
                            headlineContent = {
                                Text(nomeDaMusica(m), color = if (m.id == atualId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            },
                            supportingContent = { Column { Text("${m.artista} · ${hora.format(Date(a.em))}"); NumerosDaMusica(m.videoId) } },
                            leadingContent = { Capa(m, Modifier.size(52.dp), RoundedCornerShape(12.dp)) },
                            trailingContent = { IconButton(onClick = { aoRemover(a) }) { Icon(Icons.Rounded.Close, tr("Tirar {0} do histórico", nomeDaMusica(m))) } },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.segurarOuTocar({ aoSegurar(m) }) { aoTocar(lista.map { it.musica }.distinctBy { it.id }, lista.map { it.musica }.distinctBy { it.id }.indexOfFirst { it.id == m.id }.coerceAtLeast(0)) },
                        )
                    }
                }
            }
        }
    }
}

private enum class Periodo(private val pt: String, val dias: Int?) { Semana(txt("7 dias"), 7), Mes(txt("30 dias"), 30), Ano(txt("12 meses"), 365), Tudo(txt("Tudo"), null);

    val rotulo: String get() = tr(pt)
}

/** Mais ouvidas, artistas, tempo e horário em que mais se ouve, calculados do histórico. */
@Composable
fun TelaEstatisticas(historico: List<Audicao>, rodape: PaddingValues, aoVoltar: () -> Unit, aoRetro: () -> Unit = {}, aoTocar: (List<Musica>, Int) -> Unit) {
    var periodo by remember { mutableIntStateOf(1) }
    val p = Periodo.entries[periodo]
    val dados = remember(historico, periodo) {
        val desde = p.dias?.let { System.currentTimeMillis() - it * 86_400_000L } ?: 0L
        historico.filter { it.em >= desde }
    }
    val tempo = remember(dados) { dados.sumOf { it.ouvidoMs } }
    val musicas = remember(dados) {
        dados.groupBy { it.musica.id }.map { (_, l) -> Triple(l.first().musica, l.size, l.sumOf { it.ouvidoMs }) }.sortedByDescending { it.second }.take(10)
    }
    val artistas = remember(dados) {
        dados.groupBy { Lrc.primeiroArtista(it.musica.artista) }.filterKeys { it.isNotBlank() }
            .map { (nome, l) -> Triple(nome, l.size, l.first().musica) }.sortedByDescending { it.second }.take(10)
    }
    val porHora = remember(dados) {
        val c = Calendar.getInstance()
        IntArray(24).also { h -> dados.forEach { c.timeInMillis = it.em; h[c.get(Calendar.HOUR_OF_DAY)]++ } }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item { Topo(tr("Estatísticas"), aoVoltar) { TextButton(onClick = aoRetro, Modifier.heightIn(min = 48.dp)) { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp)); Text(tr("Retrospectiva"), Modifier.padding(start = 6.dp)) } } }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Periodo.entries.size) { i ->
                    FilterChip(periodo == i, { periodo = i }, label = { Text(Periodo.entries[i].rotulo) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
        }
        if (dados.isEmpty()) {
            item {
                Text(tr("Sem músicas ouvidas neste período."), Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@LazyColumn
        }
        item {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Cartao(tr("Tempo ouvido"), duracaoLonga(tempo), Modifier.weight(1f))
                Cartao(tr("Músicas"), dados.map { it.musica.id }.distinct().size.toString(), Modifier.weight(1f))
                Cartao(tr("Artistas"), dados.map { Lrc.primeiroArtista(it.musica.artista) }.distinct().size.toString(), Modifier.weight(1f))
            }
        }
        item { Secao(tr("Mais ouvidas")) }
        itemsIndexed(musicas, key = { _, t -> "m-" + t.first.id }) { i, (m, vezes, ms) ->
            DeslizarParaFila(m) {
                ListItem(
                    headlineContent = { Text(nomeDaMusica(m)) },
                    supportingContent = { Column { Text("${m.artista} · " + (if (vezes == 1) tr("1 vez") else tr("{0} vezes", vezes)) + " · ${duracaoLonga(ms)}"); NumerosDaMusica(m.videoId) } },
                    leadingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}", Modifier.padding(end = 10.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Capa(m, Modifier.size(48.dp), RoundedCornerShape(12.dp))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.segurarOuTocar(null) { aoTocar(musicas.map { it.first }, i) },
                )
            }
        }
        item { Secao(tr("Artistas")) }
        itemsIndexed(artistas, key = { _, t -> "a-" + t.first }) { i, (nome, vezes, m) ->
            ListItem(
                headlineContent = { Text(nome) },
                supportingContent = { Text(if (vezes == 1) tr("1 música tocada") else tr("{0} músicas tocadas", vezes)) },
                leadingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", Modifier.padding(end = 10.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Capa(m, Modifier.size(48.dp).clip(CircleShape), CircleShape)
                    }
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            )
        }
        item { Secao(tr("Horário em que você mais ouve")) }
        item { GraficoHoras(porHora) }
    }
}

@Composable
private fun Secao(t: String) = Text(t, Modifier.padding(start = 20.dp, top = 20.dp, bottom = 6.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

@Composable
private fun Cartao(titulo: String, valor: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxHeight()) {
        Column(Modifier.padding(14.dp)) {
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(titulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 24 barras, uma por hora do dia. */
@Composable
private fun GraficoHoras(porHora: IntArray) {
    val max = (porHora.maxOrNull() ?: 0).coerceAtLeast(1)
    val pico = porHora.indices.maxByOrNull { porHora[it] } ?: 0
    val c = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 20.dp).semantics(mergeDescendants = true) { contentDescription = tr("Você mais ouve por volta das {0} horas", pico) }) {
        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            porHora.forEachIndexed { h, n ->
                Box(Modifier.weight(1f).fillMaxHeight(n / max.toFloat() * .95f + .05f).clip(RoundedCornerShape(4.dp)).background(if (h == pico) c.primary else c.secondaryContainer))
            }
        }
        // Cada rótulo começa na coluna da sua hora (0, 6, 12 e 18).
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            listOf("0h", "6h", "12h", "18h").forEach { t ->
                Text(t, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
            }
        }
        Text(tr("Mais música por volta das {0}h.", pico), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
    }
}
