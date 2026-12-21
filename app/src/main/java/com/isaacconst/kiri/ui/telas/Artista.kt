package com.isaacconst.kiri.ui.telas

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
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.SecaoYtView

/** Página de um artista do YouTube Music: foto, músicas populares, álbuns, singles e parecidos. */
@Composable
fun TelaArtista(a: EstadoArtista?, rodape: PaddingValues, aoVoltar: () -> Unit, aoAbrir: (ItemYt) -> Unit) {
    if (a == null) return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item { CabecalhoVoltar(aoVoltar) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Capa(a.pagina?.foto, 0, Modifier.size(180.dp), CircleShape)
                Text(a.pagina?.nome ?: a.nome, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                a.pagina?.detalhe?.let { Text(it, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        when {
            a.carregando -> item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            a.erro != null -> item { Text(a.erro, Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
            c.carregando -> item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            c.erro != null -> item { Text(c.erro, Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        c.secoes.forEachIndexed { n, s -> item(key = "cat-$n") { SecaoYtView(s, aoAbrir) } }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
