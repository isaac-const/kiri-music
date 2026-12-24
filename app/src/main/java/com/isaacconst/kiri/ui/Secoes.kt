package com.isaacconst.kiri.ui

import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.dados.SecaoYt
import com.isaacconst.kiri.dados.TipoItem

/**
 * Uma seção do YouTube Music, desenhada conforme o que tem dentro: músicas em grade de linhas,
 * artistas em círculos e o resto em cartões. [destaque] usa o carrossel grande.
 */
@Composable
fun SecaoYtView(secao: SecaoYt, aoAbrir: (ItemYt) -> Unit, destaque: Boolean = false, acao: (() -> Unit)? = null) {
    if (secao.titulo.isNotBlank()) TituloSecao(secao.titulo, acao = acao?.let { { androidx.compose.material3.TextButton(onClick = it) { Text(tr("Ver todos")) } } })
    when {
        secao.itens.all { it.tipo == TipoItem.Musica } -> GradeMusicas(secao.itens, aoAbrir)
        destaque -> CarrosselItens(secao.itens, aoAbrir)
        secao.itens.all { it.tipo == TipoItem.Artista } -> LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(secao.itens, key = { it.id }) { a -> CartaoArtista(a, aoAbrir) }
        }
        else -> LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(secao.itens, key = { it.tipo.name + it.id }) { i -> if (i.tipo == TipoItem.Artista) CartaoArtista(i, aoAbrir) else CartaoItem(i, aoAbrir) }
        }
    }
}

@Composable
private fun GradeMusicas(itens: List<ItemYt>, aoAbrir: (ItemYt) -> Unit) {
    val linhas = minOf(4, itens.size)
    LazyHorizontalGrid(
        GridCells.Fixed(linhas), Modifier.height((80 * linhas).dp),
        contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(itens, key = { it.id }) { m ->
            Row(
                // O padding fica dentro do recorte arredondado, para o texto nunca encostar nos cantos.
                Modifier.width(300.dp).fillMaxHeight().clicavelAnimado(RoundedCornerShape(16.dp)) { aoAbrir(m) }.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Capa(m.capaUrl, 0, Modifier.size(52.dp), RoundedCornerShape(10.dp))
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(m.musica?.let { nomeDaMusica(it) } ?: m.titulo, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
                    Text(m.subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    NumerosDaMusica(m.musica?.videoId, tamanho = 11.sp)
                }
            }
        }
    }
}

@Composable
fun CartaoItem(i: ItemYt, aoAbrir: (ItemYt) -> Unit) {
    Column(Modifier.width(166.dp).clicavelAnimado(RoundedCornerShape(24.dp)) { aoAbrir(i) }.padding(8.dp)) {
        Capa(i.capaUrl, 0, Modifier.size(150.dp), RoundedCornerShape(20.dp))
        Text(i.musica?.let { nomeDaMusica(it) } ?: i.titulo, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (i.subtitulo.isNotBlank()) Text(i.subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        NumerosDaMusica(i.musica?.videoId, tamanho = 11.sp)
    }
}

@Composable
fun CartaoArtista(a: ItemYt, aoAbrir: (ItemYt) -> Unit) {
    Column(Modifier.width(120.dp).clicavelAnimado(RoundedCornerShape(24.dp)) { aoAbrir(a) }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Capa(a.capaUrl, 0, Modifier.size(96.dp), CircleShape)
        Text(a.titulo, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CarrosselItens(itens: List<ItemYt>, aoAbrir: (ItemYt) -> Unit) {
    val estado = rememberCarouselState { itens.size }
    HorizontalMultiBrowseCarousel(
        state = estado, preferredItemWidth = 262.dp, itemSpacing = 8.dp,
        contentPadding = PaddingValues(horizontal = 20.dp), modifier = Modifier.height(248.dp),
    ) { n ->
        val p = itens[n]
        val info = carouselItemDrawInfo
        val aberto = if (info.maxSize > info.minSize) ((info.size / info.maxSize - 0.8f) / 0.2f).coerceIn(0f, 1f) else 1f
        Box(Modifier.fillMaxHeight().maskClip(RoundedCornerShape(28.dp)).clickable { aoAbrir(p) }) {
            Capa(p.capaUrl, 0, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.25f to Color.Transparent, 0.6f to Color.Black.copy(alpha = .62f), 1f to Color.Black.copy(alpha = .86f))))
            if (aberto > 0.05f) Column(Modifier.align(Alignment.BottomStart).padding(16.dp).graphicsLayer { alpha = aberto }) {
                Text(p.titulo, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (p.subtitulo.isNotBlank()) Text(p.subtitulo, color = Color.White.copy(alpha = .92f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
