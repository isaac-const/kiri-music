package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.ui.Falhou
import com.isaacconst.kiri.ui.Esperando
import com.isaacconst.kiri.EstadoCategoria
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.EstadoArtista
import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.SecaoYtView

/** Página de um artista do YouTube Music: foto, músicas populares, álbuns, singles e parecidos. */
@Composable
fun TelaArtista(a: EstadoArtista?, rodape: PaddingValues, aoVoltar: () -> Unit, aoAbrir: (ItemYt) -> Unit, aoTocar: (aleatorio: Boolean) -> Unit) {
    if (a == null) return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item { CabecalhoVoltar(aoVoltar) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Capa(a.pagina?.foto, 0, Modifier.size(180.dp), CircleShape)
                Text(a.pagina?.nome ?: a.nome, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                a.pagina?.detalhe?.let { Text(it, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (a.pagina?.secoes?.any { s -> s.itens.any { it.musica?.tocavel == true } } == true) {
                    Row(Modifier.padding(top = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { aoTocar(false) }, enabled = !a.preparando, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Text(tr("Tocar"), Modifier.padding(start = 6.dp))
                        }
                        FilledTonalButton(onClick = { aoTocar(true) }, enabled = !a.preparando, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Shuffle, null)
                            Text(tr("Aleatório"), Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
        when {
            a.carregando -> item { Esperando() }
            a.erro != null -> item { Falhou(a.erro) }
        }
        a.pagina?.secoes?.forEachIndexed { n, s -> item(key = "art-$n") { SecaoYtView(s, aoAbrir) } }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

/** Página de um clima ou gênero do YouTube Music. */
@Composable
fun TelaCategoria(c: EstadoCategoria?, rodape: PaddingValues, aoVoltar: () -> Unit, aoAbrir: (ItemYt) -> Unit) {
    if (c == null) return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item { CabecalhoVoltar(aoVoltar) }
        item {
            Text(c.clima.titulo, Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        when {
            c.carregando -> item { Esperando() }
            c.erro != null -> item { Falhou(c.erro) }
        }
        c.secoes.forEachIndexed { n, s -> item(key = "cat-$n") { SecaoYtView(s, aoAbrir) } }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
