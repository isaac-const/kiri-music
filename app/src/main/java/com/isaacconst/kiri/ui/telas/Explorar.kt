package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.ui.Mascote
import com.isaacconst.kiri.ui.HumorMascote
import com.isaacconst.kiri.ui.Falhou
import com.isaacconst.kiri.ui.Esperando
import com.isaacconst.kiri.ui.DeslizarParaFila
import com.isaacconst.kiri.dados.ItemYt
import com.isaacconst.kiri.FiltroBusca
import com.isaacconst.kiri.dados.Clima
import com.isaacconst.kiri.dados.GrupoClimas
import com.isaacconst.kiri.dados.TipoItem
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.TextButton
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import com.isaacconst.kiri.dados.SecaoYt
import com.isaacconst.kiri.ui.NumerosDaMusica
import com.isaacconst.kiri.ui.SecaoYtView

import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip

import com.isaacconst.kiri.Busca
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.LocalSelecao
import com.isaacconst.kiri.ui.ListaDaTela
import com.isaacconst.kiri.ui.miniatura
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.foundation.clickable
import androidx.compose.material3.Checkbox
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.isaacconst.kiri.ui.TituloSecao
import com.isaacconst.kiri.ui.tempo
import com.isaacconst.kiri.ui.clicavelAnimado
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ChevronRight
import com.isaacconst.kiri.ui.nomeDaMusica

@Composable
fun TelaExplorar(
    rodape: PaddingValues,
    focarBusca: Boolean,
    online: Busca,
    aoDigitar: (String) -> Unit,
    aoTocarMusica: (Musica, List<Musica>) -> Unit,
    aoTocarFila: (Musica, List<Musica>) -> Unit = aoTocarMusica,
    aoFiltrar: (FiltroBusca) -> Unit = {},
    aoMais: () -> Unit = {},
    aoTocarDepois: (Musica) -> Unit = {},
    aoAbrirItem: (ItemYt) -> Unit = {},
    recentes: List<String> = emptyList(),
    aoEsquecerBusca: (String) -> Unit = {},
    climas: List<GrupoClimas> = emptyList(),
    aoAbrirClima: (Clima) -> Unit = {},
    aoVoz: () -> Unit = {},
    aoDescobrir: (() -> Unit)? = null,
) {
    val busca = online.termo
    val musicasDaVez = online.musicas(if (online.filtro == FiltroBusca.Tudo) FiltroBusca.Musicas else online.filtro)
    ListaDaTela(if (busca.isNotBlank()) musicasDaVez else emptyList())
    val foco = remember { FocusRequester() }
    // As buscas recentes só aparecem com o campo em foco, para a tela ficar mais limpa.
    var campoEmFoco by remember { mutableStateOf(false) }
    val teclado = LocalSoftwareKeyboardController.current
    LaunchedEffect(focarBusca) { if (focarBusca) foco.requestFocus() }
    val lista = rememberLazyListState()
    // Chegou perto do fim de uma lista filtrada: pede a próxima página.
    val noFim by remember { derivedStateOf { lista.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= lista.layoutInfo.totalItemsCount - 4 } == true } }
    LaunchedEffect(noFim, online.filtro, online.temMais) { if (noFim && online.temMais && busca.isNotBlank()) aoMais() }
    LaunchedEffect(online.filtro, busca.isBlank()) { if (lista.firstVisibleItemIndex > 1) lista.scrollToItem(1) }
    LazyColumn(Modifier.fillMaxSize(), state = lista, contentPadding = rodape) {
        item {
            Text(tr("Explorar"), Modifier.statusBarsPadding().padding(start = 20.dp, top = 14.dp, bottom = 12.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(56.dp)) {
                Row(Modifier.padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        if (busca.isEmpty()) Text(tr("Buscar no YouTube Music"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BasicTextField(
                            busca, aoDigitar, singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { teclado?.hide() }),
                            modifier = Modifier.fillMaxWidth().focusRequester(foco).onFocusChanged { campoEmFoco = it.isFocused },
                        )
                    }
                    if (busca.isNotEmpty()) IconButton(onClick = { aoDigitar("") }) { Icon(Icons.Rounded.Close, tr("Limpar busca")) }
                    IconButton(onClick = aoVoz) { Icon(Icons.Rounded.Mic, tr("Achar música pela voz")) }
                }
            }
        }
        if (busca.isNotBlank()) {
            if (online.sugestoes.isNotEmpty()) item(key = "sugestoes") {
                LazyRow(Modifier.padding(top = 10.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(online.sugestoes, key = { it }) { s ->
                        SuggestionChip(
                            onClick = { aoDigitar(s); teclado?.hide() },
                            label = { Text(s) },
                            icon = { Icon(Icons.Rounded.Search, null, Modifier.size(18.dp)) },
                            modifier = Modifier.heightIn(min = 44.dp),
                        )
                    }
                }
            }
            item(key = "filtros") {
                LazyRow(Modifier.padding(top = 6.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FiltroBusca.entries, key = { it.name }) { f ->
                        FilterChip(
                            selected = online.filtro == f, onClick = { aoFiltrar(f) }, label = { Text(f.rotulo) },
                            leadingIcon = if (online.filtro == f) { { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) } } else null,
                            modifier = Modifier.heightIn(min = 44.dp),
                        )
                    }
                }
            }
            val filtro = online.filtro
            when {
                online.buscando && online.vazio -> item { Carregando() }
                online.erro != null && online.vazio -> item { Falhou(online.erro) }
                filtro == FiltroBusca.Tudo -> {
                    if (online.vazio) { if (!online.buscando) item { NadaEncontrado() } }
                    else {
                        online.melhor?.let { melhor ->
                            item(key = "melhor") { TituloSecao(tr("Melhor resultado")) }
                            item(key = "melhor-cartao") { CartaoMelhorResultado(melhor) { aoAbrirItem(melhor) } }
                            items(online.melhorMusicas.take(3), key = { "mm-" + it.id }) { m -> LinhaMusica(m, aoSegurar = { aoTocarDepois(m) }) { aoTocarMusica(m, online.melhorMusicas) } }
                        }
                        val musicas = online.musicas(FiltroBusca.Musicas)
                        if (musicas.isNotEmpty()) {
                            item(key = "t-musicas") { TituloSecao(tr("Músicas"), acao = { TextButton(onClick = { aoFiltrar(FiltroBusca.Musicas) }) { Text(tr("Ver todas")) } }) }
                            items(musicas.take(5), key = { "m-" + it.id }) { m -> LinhaMusica(m, aoSegurar = { aoTocarDepois(m) }) { aoTocarMusica(m, musicas) } }
                        }
                        val videos = online.musicas(FiltroBusca.Videos)
                        if (videos.isNotEmpty()) {
                            item(key = "t-videos") { TituloSecao(tr("Vídeos"), acao = { TextButton(onClick = { aoFiltrar(FiltroBusca.Videos) }) { Text(tr("Ver todos")) } }) }
                            items(videos.take(4), key = { "v-" + it.id }) { m -> LinhaMusica(m, aoSegurar = { aoTocarDepois(m) }) { aoTocarMusica(m, videos) } }
                        }
                        // Carrosséis na ordem do YouTube Music; "Ver todos" abre o filtro daquele tipo.
                        listOf(FiltroBusca.Albuns, FiltroBusca.Destaque, FiltroBusca.Artistas, FiltroBusca.Comunidade).forEach { f ->
                            val lista = online.itens(f)
                            if (lista.isNotEmpty()) item(key = "c-" + f.name) { SecaoYtView(SecaoYt(f.rotulo, lista.take(12)), aoAbrirItem, acao = { aoFiltrar(f) }) }
                        }
                    }
                }
                filtro == FiltroBusca.Musicas || filtro == FiltroBusca.Videos || filtro == FiltroBusca.Episodios -> {
                    if (musicasDaVez.isEmpty() && filtro in online.carregados) item { NadaEncontrado() }
                    else if (musicasDaVez.isEmpty()) item { Carregando() }
                    items(online.itens(), key = { "f-" + it.id }) { i ->
                        val m = i.musica
                        if (m != null) LinhaMusica(m, aoSegurar = { aoTocarDepois(m) }) { if (filtro == FiltroBusca.Episodios) aoTocarFila(m, musicasDaVez) else aoTocarMusica(m, musicasDaVez) }
                    }
                }
                else -> {
                    val itens = online.itens()
                    if (itens.isEmpty() && filtro in online.carregados) item { NadaEncontrado() }
                    else if (itens.isEmpty()) item { Carregando() }
                    items(itens, key = { "i-" + it.tipo.name + it.id }) { i -> LinhaItem(i) { aoAbrirItem(i) } }
                }
            }
            if (online.carregandoMais) item { Carregando() }
        } else {
            if (aoDescobrir != null) item(key = "descobrir") { CartaoDescobrir(aoDescobrir, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) }
            if (recentes.isNotEmpty() && campoEmFoco) {
                item { TituloSecao(tr("Buscas recentes")) }
                items(recentes, key = { "r-$it" }) { q ->
                    ListItem(
                        headlineContent = { Text(q, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingContent = { Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        trailingContent = { IconButton(onClick = { aoEsquecerBusca(q) }) { Icon(Icons.Rounded.Close, tr("Apagar {0} do histórico", q)) } },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(16.dp)).clickable { aoDigitar(q) },
                    )
                }
            }
            if (climas.isEmpty()) {
                item { TituloSecao(tr("Climas e gêneros")) }
                item { Carregando() }
            }
            climas.forEachIndexed { n, g ->
                item(key = "cg-$n") { GradeClimas(g, aoAbrirClima) }
            }
        }
    }
}

/** Cartão grande do topo da busca: artista, álbum, música ou playlist que mais combina. */
@Composable
private fun CartaoMelhorResultado(i: ItemYt, aoAbrir: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val tipo = when (i.tipo) { TipoItem.Artista -> tr("Artista"); TipoItem.Album -> tr("Álbum"); TipoItem.Playlist -> tr("Playlist"); TipoItem.Podcast -> tr("Podcast"); TipoItem.Musica -> tr("Música") }
    Surface(
        shape = RoundedCornerShape(28.dp), color = c.secondaryContainer, contentColor = c.onSecondaryContainer,
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clicavelAnimado(RoundedCornerShape(28.dp)) { aoAbrir() },
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Capa(miniatura(i.capaUrl, 288), 0, Modifier.size(96.dp), if (i.tipo == TipoItem.Artista) CircleShape else RoundedCornerShape(22.dp))
            Column(Modifier.weight(1f)) {
                Text(tipo, style = MaterialTheme.typography.labelLarge)
                Text(i.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // O YouTube Music repete o tipo no começo do subtítulo ("Artista • 34 mi ouvintes"): o rótulo de cima já diz isso.
                val detalhe = i.subtitulo.removePrefix("$tipo • ").removePrefix("$tipo · ")
                if (detalhe.isNotBlank()) Text(detalhe, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(if (i.tipo == TipoItem.Musica) Icons.Rounded.PlayArrow else Icons.Rounded.ChevronRight, if (i.tipo == TipoItem.Musica) tr("Tocar") else tr("Abrir"), Modifier.size(28.dp))
        }
    }
}

@Composable
private fun Carregando() = Esperando(humor = HumorMascote.Procurando, texto = tr("Procurando"))

@Composable
private fun NadaEncontrado() = Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Mascote(HumorMascote.Confuso, Modifier.width(144.dp))
    Text(tr("Nada encontrado."), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Aviso(texto: String) =
    Text(texto, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

/** Grupo de climas ou gêneros em duas colunas, com a cor de cada um numa faixa à esquerda. */
@Composable
private fun GradeClimas(g: GrupoClimas, aoAbrir: (Clima) -> Unit) {
    var todos by rememberSaveable(g.titulo) { mutableStateOf(false) }
    val mostrar = if (todos) g.itens else g.itens.take(8)
    TituloSecao(g.titulo.ifBlank { tr("Climas e gêneros") }, acao = if (g.itens.size > 8) { { TextButton(onClick = { todos = !todos }) { Text(if (todos) tr("Menos") else tr("Ver todos")) } } } else null)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        mostrar.chunked(2).forEach { par ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                par.forEach { c ->
                    val cor = c.cor?.let { Color(it.toInt()) } ?: MaterialTheme.colorScheme.primary
                    // A cor do clima tinge o cartão inteiro.
                    Surface(onClick = { aoAbrir(c) }, shape = RoundedCornerShape(16.dp), color = lerp(MaterialTheme.colorScheme.surfaceContainerHigh, cor, .22f), modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Box(contentAlignment = Alignment.CenterStart) {
                            Text(c.titulo, Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (par.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Linha de artista, álbum ou playlist nos resultados filtrados. */
@Composable
fun LinhaItem(i: ItemYt, aoClicar: () -> Unit) {
    ListItem(
        headlineContent = { Text(i.musica?.let { nomeDaMusica(it) } ?: i.titulo, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = if (i.subtitulo.isNotBlank()) { { Text(i.subtitulo, maxLines = 2, overflow = TextOverflow.Ellipsis) } } else null,
        leadingContent = { Capa(miniatura(i.capaUrl, 144), 0, Modifier.size(56.dp), if (i.tipo == TipoItem.Artista) CircleShape else RoundedCornerShape(12.dp)) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = aoClicar),
    )
}

@Composable
fun LinhaMusica(m: Musica, tocandoAgora: Boolean = false, aoSegurar: (() -> Unit)? = null, aoClicar: () -> Unit) {
    val sel = LocalSelecao.current
    val selecionando = sel?.ativa == true
    val marcada = selecionando && sel.marcada(m)
    val c = MaterialTheme.colorScheme
    // A linha marcada tem fundo escuro no alto contraste: texto e números usam o par dele.
    val titulo = if (marcada) c.onSecondaryContainer else if (tocandoAgora) c.primary else c.onSurface
    val apoio = if (marcada) c.onSecondaryContainer else c.onSurfaceVariant
    DeslizarParaFila(m, ligado = !selecionando) {
        ListItem(
            headlineContent = { Text(nomeDaMusica(m), maxLines = 2, overflow = TextOverflow.Ellipsis, color = titulo) },
            supportingContent = {
                Column {
                    Text(if (m.duracaoMs > 0) "${m.artista} · ${tempo(m.duracaoMs)}" else m.artista)
                    NumerosDaMusica(m.videoId, cor = apoio)
                }
            },
            leadingContent = {
                Box(contentAlignment = Alignment.Center) {
                    Capa(m.copy(capaUrl = miniatura(m.capaUrl, 144)), Modifier.size(52.dp), RoundedCornerShape(12.dp))
                    if (marcada) Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = .82f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            },
            trailingContent = if (selecionando) { { Checkbox(marcada, onCheckedChange = null) } } else null,
            colors = ListItemDefaults.colors(containerColor = if (marcada) c.secondaryContainer else c.surface, supportingColor = apoio),
            modifier = Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(16.dp)).combinedClickable(
                onLongClick = if (selecionando) ({ sel.alternar(m) }) else aoSegurar,
                onClick = { if (selecionando) sel.alternar(m) else aoClicar() },
            ).semantics { if (selecionando) stateDescription = if (marcada) tr("Selecionada") else tr("Não selecionada") },
        )
    }
}
