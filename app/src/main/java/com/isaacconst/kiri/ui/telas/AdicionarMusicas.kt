package com.isaacconst.kiri.ui.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.ui.ListaDaTela
import com.isaacconst.kiri.ui.LocalSelecao
import com.isaacconst.kiri.ui.Selecao
import com.isaacconst.kiri.ui.qtd
import kotlinx.coroutines.delay

/**
 * Escolhe várias músicas de uma vez para uma playlist do app: das tocadas há pouco, do Gostei,
 * das baixadas ou da busca no YouTube Music. As que já estão na playlist não aparecem.
 */
@Composable
fun TelaAdicionarMusicas(
    nomePlaylist: String,
    jaNaPlaylist: Set<String>,
    fontes: List<Pair<String, List<Musica>>>,
    pesquisar: suspend (String) -> List<Musica>,
    aoVoltar: () -> Unit,
    aoAdicionar: (List<Musica>) -> Unit,
) {
    val sel = remember { Selecao().apply { comecar() } }
    var termo by rememberSaveable { mutableStateOf("") }
    var achadas by remember { mutableStateOf<List<Musica>?>(null) }
    var buscando by remember { mutableStateOf(false) }
    val disponiveis = fontes.filter { it.second.isNotEmpty() }
    var aba by rememberSaveable { mutableStateOf(disponiveis.firstOrNull()?.first.orEmpty()) }
    LaunchedEffect(termo) {
        if (termo.isBlank()) { achadas = null; buscando = false; return@LaunchedEffect }
        delay(400)
        buscando = true
        achadas = runCatching { pesquisar(termo) }.getOrDefault(emptyList())
        buscando = false
    }
    val lista = (achadas ?: disponiveis.firstOrNull { it.first == aba }?.second ?: disponiveis.firstOrNull()?.second.orEmpty())
        .filter { it.id !in jaNaPlaylist && it.tocavel }
    CompositionLocalProvider(LocalSelecao provides sel) {
        ListaDaTela(lista)
        Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
            CabecalhoVoltar(aoVoltar, "Adicionar a $nomePlaylist")
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(52.dp)) {
                Row(Modifier.padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        if (termo.isEmpty()) Text("Buscar no YouTube Music", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                        BasicTextField(
                            termo, { termo = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        )
                    }
                    if (termo.isNotEmpty()) IconButton(onClick = { termo = "" }) { Icon(Icons.Rounded.Close, "Limpar busca") }
                }
            }
            if (achadas == null && disponiveis.size > 1) LazyRow(
                Modifier.padding(top = 10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(disponiveis, key = { it.first }) { (nome, _) ->
                    FilterChip(aba == nome, onClick = { aba = nome }, label = { Text(nome) }, modifier = Modifier.heightIn(min = 40.dp))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    buscando -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    lista.isEmpty() -> Text(
                        if (achadas != null) "Nada novo encontrado." else "Busque uma música acima.",
                        Modifier.align(Alignment.Center).padding(24.dp), textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(lista, key = { it.id }) { m -> LinhaMusica(m) {} }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (sel.itens.isEmpty()) "Toque para marcar" else "${qtd(sel.itens.size)} marcadas".replace("música marcadas", "música marcada"),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                )
                Button(onClick = { aoAdicionar(sel.itens.toList()) }, enabled = sel.itens.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp)) { Text("Adicionar") }
            }
        }
    }
}
