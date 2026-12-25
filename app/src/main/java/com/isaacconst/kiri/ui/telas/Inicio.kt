package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.Textos
import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.ui.humorDoErro
import com.isaacconst.kiri.ui.Esperando
import com.isaacconst.kiri.EstadoInicio
import com.isaacconst.kiri.dados.ChipYt
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.dados.TipoItem
import com.isaacconst.kiri.ui.SecaoYtView
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.Button

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.dados.Exemplos
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.PlayBiscoito
import com.isaacconst.kiri.ui.TituloSecao
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.Settings
import com.isaacconst.kiri.R
import com.isaacconst.kiri.dados.SecaoYt
import com.isaacconst.kiri.dados.Musica
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TelaInicio(
    rodape: PaddingValues,
    aoBuscar: () -> Unit,
    aoAbrirAjustes: () -> Unit,
    yt: EstadoInicio = EstadoInicio(),
    fotoConta: String? = null,
    aoAbrirItem: (ItemYt) -> Unit = {},
    aoChip: (ChipYt?) -> Unit = {},
    recentes: List<Musica> = emptyList(),
    aoHistorico: () -> Unit = {},
    aoRetro: (() -> Unit)? = null,
    logado: Boolean = false,
    aoConectar: () -> Unit = {},
    aoRecarregar: () -> Unit = {},
) {
    val secaoRecentes = remember(recentes, Textos.atual) {
        SecaoYt(tr("Tocadas recentemente"), recentes.take(16).map { ItemYt(TipoItem.Musica, it.id, it.titulo, it.artista, it.capaUrl, it) })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item {
            Row(Modifier.statusBarsPadding().padding(start = 16.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                // O mascote sem fundo, com contorno lilás que aparece no tema claro e no escuro.
                Image(painterResource(R.drawable.ic_mascote), null, Modifier.size(width = 33.dp, height = 28.5.dp))
                Text("Kiri Music", Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = aoHistorico) { Icon(Icons.Rounded.History, tr("Histórico")) }
                IconButton(onClick = aoBuscar) { Icon(Icons.Rounded.Search, tr("Buscar")) }
            }
        }
        val pagina = yt.pagina
        if (!logado) item(key = "conectar") { CartaoConectar(aoConectar, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).animateItem(fadeInSpec = null, fadeOutSpec = null)) }
        if (pagina != null && pagina.secoes.isNotEmpty()) {
            if (pagina.chips.isNotEmpty()) item(key = "chips") {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    items(pagina.chips, key = { it.titulo }) { c ->
                        val sel = yt.chip == c.titulo
                        Surface(
                            onClick = { aoChip(if (sel) null else c) }, shape = RoundedCornerShape(10.dp),
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.heightIn(min = 40.dp).animateItem(fadeInSpec = null, fadeOutSpec = null),
                        ) { Text(c.titulo, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) }
                    }
                }
            }
            if (yt.carregando) item(key = "carregando") { LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) }
            if (aoRetro != null && yt.chip == null) item(key = "retro") { CartaoRetro(aoRetro, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).animateItem(fadeInSpec = null, fadeOutSpec = null)) }
            if (recentes.isNotEmpty() && yt.chip == null) item(key = "recentes") { Column(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) { SecaoYtView(secaoRecentes, aoAbrirItem) } }
            // A primeira seção de álbuns ou playlists vira o carrossel grande, como o "Feito para você".
            val destaque = pagina.secoes.indexOfFirst { s -> s.itens.none { it.tipo == TipoItem.Musica } && s.itens.none { it.tipo == TipoItem.Artista } }
            pagina.secoes.forEachIndexed { n, secao ->
                item(key = "secao-$n-${secao.titulo}") { Column(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) { SecaoYtView(secao, aoAbrirItem, destaque = n == destaque) } }
            }
            item { Spacer(Modifier.height(16.dp)) }
        } else {
            // Com o que mostrar, o carregamento é só a barra fina; o mascote fica para a tela vazia.
            if (yt.carregando && recentes.isNotEmpty()) item(key = "carregando") { LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) }
            if (recentes.isNotEmpty()) item(key = "recentes") { SecaoYtView(secaoRecentes, aoAbrirItem) }
            when {
                yt.carregando -> if (recentes.isEmpty()) item(key = "carregando") { Esperando() }
                yt.erro -> item(key = "erro") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Vazio(tr("Sem conexão com o YouTube Music"), tr("Confira a internet e tente de novo."), humorDoErro())
                        Button(onClick = aoRecarregar, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Tentar de novo")) }
                    }
                }
                recentes.isEmpty() -> item(key = "vazio") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Vazio(tr("Comece por uma busca"), tr("Procure uma música ou um artista e ela aparece aqui depois de tocar."))
                        Button(onClick = aoBuscar, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Buscar música")) }
                    }
                }
            }
        }
    }
}
