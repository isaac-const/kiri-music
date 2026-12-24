package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.yt.EstatVideo

private val TETOS = listOf(100_000L, 1_000_000L, 5_000_000L, 20_000_000L)

/**
 * Filtros de uma lista do Descobrir: as pílulas trocam na hora o limite de views ([comTeto]); o painel de
 * Filtros junta isso à escolha de em quais artistas se basear.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltrosDescobrir(comTeto: Boolean, teto: Long, escolhidos: Set<String>, favoritos: () -> List<String>, aoMudar: (Long, Set<String>) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    // Em linhas, e não rolando para o lado: assim a opção marcada nunca fica escondida fora da tela.
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        if (comTeto) TETOS.forEach { t -> PilulaTeto(t, t == teto) { if (t != teto) aoMudar(t, escolhidos) } }
        FilterChip(
            selected = escolhidos.isNotEmpty(), onClick = { aberto = true },
            label = { Text(if (escolhidos.isEmpty()) tr("Filtros") else tr("Filtros · {0}", escolhidos.size), maxLines = 1) },
            leadingIcon = { Icon(Icons.Rounded.Tune, null, Modifier.size(FilterChipDefaults.IconSize)) },
        )
    }
    if (!aberto) return
    var novoTeto by remember { mutableStateOf(teto) }
    var nomes by remember { mutableStateOf(escolhidos) }
    val artistas = remember { (escolhidos + favoritos()).distinct() }
    ModalBottomSheet(onDismissRequest = { aberto = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            if (comTeto) {
                Secao(tr("Views por música"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TETOS.forEach { t -> PilulaTeto(t, t == novoTeto) { novoTeto = t } } }
            }
            Secao(tr("Parecido com"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = nomes.isEmpty(), onClick = { nomes = emptySet() }, label = { Text(tr("Todos os favoritos"), maxLines = 1) })
                artistas.forEach { n ->
                    FilterChip(selected = n in nomes, onClick = { nomes = if (n in nomes) nomes - n else nomes + n }, label = { Text(n, maxLines = 1) })
                }
            }
            Button(onClick = { aberto = false; aoMudar(novoTeto, nomes) }, Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 48.dp)) { Text(tr("Aplicar")) }
        }
    }
}

@Composable
private fun Secao(titulo: String) =
    Text(titulo, Modifier.padding(top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

@Composable
private fun PilulaTeto(teto: Long, marcada: Boolean, aoClicar: () -> Unit) = FilterChip(
    selected = marcada, onClick = aoClicar, label = { Text(tr("Até {0}", EstatVideo.curto(teto)), maxLines = 1) },
    leadingIcon = { Icon(Icons.Rounded.Visibility, tr("Views"), Modifier.size(FilterChipDefaults.IconSize)) },
)
