package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.layout.width
import com.isaacconst.kiri.ui.Mascote
import com.isaacconst.kiri.ui.HumorMascote
import com.isaacconst.kiri.ui.Falhou
import com.isaacconst.kiri.ui.Esperando
import com.isaacconst.kiri.ui.NumerosDaMusica
import com.isaacconst.kiri.dados.ItemYt
import androidx.compose.ui.graphics.Shape

import com.isaacconst.kiri.BibliotecaYt
import com.isaacconst.kiri.dados.ContaYt
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isaacconst.kiri.dados.Exemplos
import com.isaacconst.kiri.dados.Origem
import com.isaacconst.kiri.dados.Playlist
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.DialogoNovaPlaylist
import com.isaacconst.kiri.ui.qtd
import com.isaacconst.kiri.ui.ListaDaTela
import androidx.compose.ui.graphics.vector.ImageVector
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.PlaylistApp
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.isaacconst.kiri.ui.LocalSelecao
import com.isaacconst.kiri.ui.clicavelAnimado
import com.isaacconst.kiri.ui.miniatura
import com.isaacconst.kiri.ui.nomeDaMusica

/** Clique sem o brilho de toque, para áreas grandes com conteúdo próprio. */
fun Modifier.clickableSemCor(aoClicar: () -> Unit): Modifier = composed {
    clickable(remember { MutableInteractionSource() }, indication = androidx.compose.material3.ripple(), onClick = aoClicar)
}

private val abas = listOf(txt("Playlists"), txt("Baixadas"), txt("No aparelho"), txt("Álbuns"), txt("Artistas"))

@Composable
fun TelaBiblioteca(
    rodape: PaddingValues,
    conta: ContaYt?,
    yt: BibliotecaYt,
    aoAbrirPlaylist: (Playlist) -> Unit,
    aoConectar: () -> Unit,
    aoRecarregar: () -> Unit,
    aoAbrirItem: (ItemYt) -> Unit = {},
    local: BibliotecaLocal = BibliotecaLocal(),
    aba: Int = 0,
    aoAba: (Int) -> Unit = {},
) {
    ListaDaTela(when (aba) { 1 -> local.baixadas; 2 -> local.aparelho.orEmpty(); else -> emptyList() })
    var criando by remember { mutableStateOf(false) }
    if (criando) DialogoNovaPlaylist(aoFechar = { criando = false }) { nome, noYt -> local.aoNovaPlaylist(nome, noYt); criando = false }
    val ctx = LocalContext.current
    val permissao = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var podeLer by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, permissao) == PackageManager.PERMISSION_GRANTED) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> podeLer = ok; if (ok) local.aoCarregarAparelho() }
    LaunchedEffect(aba, podeLer) { if (aba == 2 && podeLer && local.aparelho == null) local.aoCarregarAparelho() }
    val playlistsApp: LazyGridScope.() -> Unit = {
        item { BlocoNova(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) { criando = true } }
        items(local.playlists, key = { it.id }) { p ->
            BlocoPlaylist(Playlist(p.nome, qtd(p.musicas.size), 0, p.origem, p.musicas.size, id = p.id, capaUrl = p.musicas.firstOrNull { it.capaUrl != null }?.capaUrl)) { local.aoAbrirPlaylistApp(p) }
        }
    }
    // Sempre pelo menos duas colunas, mesmo em telas estreitas; em telas largas cabem mais.
    val colunas = (LocalConfiguration.current.screenWidthDp / 180).coerceAtLeast(2)
    LazyVerticalGrid(
        GridCells.Fixed(colunas), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = rodape.calculateBottomPadding()),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Biblioteca"), Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    // Grade ou lista só faz sentido onde há músicas soltas.
                    if (aba == 1 || aba == 2) IconButton(onClick = { local.aoMudarGrade(!local.grade) }) {
                        Icon(if (local.grade) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView, if (local.grade) tr("Ver em lista") else tr("Ver em grade"))
                    }
                }
                Row(Modifier.padding(top = 14.dp, bottom = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    abas.forEachIndexed { i, nome ->
                        val sel = i == aba
                        Surface(
                            onClick = { aoAba(i) }, shape = RoundedCornerShape(19.dp),
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        ) { Text(tr(nome), Modifier.padding(horizontal = 16.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) }
                    }
                }
            }
        }
        when (aba) {
            0 -> if (conta != null) {
                item {
                    BlocoGostei(if (yt.carregando && yt.curtidas.isEmpty()) tr("Carregando") else if (yt.curtidas.size == 1) tr("1 música") else tr("{0} músicas", yt.curtidas.size)) {
                        aoAbrirPlaylist(Playlist(tr("Gostei"), "", 0, Origem.YtMusic, yt.curtidas.size, id = "LM"))
                    }
                }
                playlistsApp()
                items(yt.playlists, key = { it.id ?: it.nome }) { p -> BlocoPlaylist(p) { aoAbrirPlaylist(p) } }
                if (yt.carregando && yt.playlists.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Esperando()
                }
                if (yt.erro != null) item(span = { GridItemSpan(maxLineSpan) }) { Falhou(yt.erro, aoTentar = aoRecarregar) }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) { CartaoConectar(aoConectar) }
                if (yt.curtidas.isNotEmpty()) item {
                    BlocoGostei(if (yt.curtidas.size == 1) tr("1 música") else tr("{0} músicas", yt.curtidas.size)) {
                        aoAbrirPlaylist(Playlist(tr("Gostei"), "", 0, Origem.NoApp, yt.curtidas.size, id = "LM"))
                    }
                }
                playlistsApp()
            }
            1 -> listaMusicas(
                local.baixadas, tr("Baixadas"), local,
                cabecalho = buildString {
                    append(qtd(local.baixadas.size)); if (local.espacoMb > 0) append(tr(" · {0} MB", local.espacoMb))
                    if (local.baixando > 0) append(tr(" · baixando {0}", local.baixando))
                },
                vazio = { Vazio(tr("Nenhuma música baixada"), tr("Segure uma música e toque em Baixar para ouvir sem internet.")) },
            )
            2 -> if (!podeLer) item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Vazio(tr("Músicas do aparelho"), tr("Permita o acesso às músicas do aparelho."))
                    Button(onClick = { pedir.launch(permissao) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Permitir acesso")) }
                }
            } else if (local.aparelho == null) item(span = { GridItemSpan(maxLineSpan) }) {
                Esperando()
            } else listaMusicas(
                local.aparelho, tr("No aparelho"), local, cabecalho = qtd(local.aparelho.size),
                vazio = { Vazio(tr("Nenhuma música no aparelho"), tr("Arquivos de áudio com mais de 30 segundos aparecem aqui.")) },
            )
            3 -> if (conta != null && yt.albuns.isNotEmpty()) {
                items(yt.albuns, key = { "al-" + it.id }) { a -> BlocoItem(a, null) { aoAbrirItem(a) } }
            } else item(span = { GridItemSpan(maxLineSpan) }) {
                if (conta != null) Vazio(tr("Nenhum álbum salvo ainda"), if (yt.carregando) tr("Carregando seus álbuns.") else tr("Os álbuns que você salvar no YouTube Music aparecem aqui."))
                else Vazio(tr("Nenhum álbum salvo ainda"), tr("Quando você conectar o YouTube Music em Configurações, seus álbuns aparecem aqui."))
            }
            else -> if (conta != null && yt.artistas.isNotEmpty()) {
                items(yt.artistas, key = { "ar-" + it.id }) { a -> BlocoItem(a, CircleShape) { aoAbrirItem(a) } }
            } else if (conta != null) item(span = { GridItemSpan(maxLineSpan) }) {
                Vazio(tr("Nenhum artista seguido ainda"), tr("Os artistas em que você se inscrever no YouTube Music aparecem aqui."))
            } else item(span = { GridItemSpan(maxLineSpan) }) {
                Vazio(tr("Nenhum artista seguido ainda"), tr("Quando você conectar o YouTube Music em Configurações, seus artistas aparecem aqui."))
            }
        }
    }
}

/** Músicas do aparelho, baixadas e playlists do app, com o que a Biblioteca faz com elas. */
class BibliotecaLocal(
    val playlists: List<PlaylistApp> = emptyList(),
    val baixadas: List<Musica> = emptyList(),
    val baixando: Int = 0,
    val espacoMb: Long = 0,
    val aparelho: List<Musica>? = null,
    val tocandoId: String? = null,
    val aoNovaPlaylist: (String, Boolean) -> Unit = { _, _ -> },
    val aoAbrirPlaylistApp: (PlaylistApp) -> Unit = {},
    val aoCarregarAparelho: () -> Unit = {},
    val aoTocar: (List<Musica>, Int, String) -> Unit = { _, _, _ -> },
    val aoSegurar: (Musica) -> Unit = {},
    val grade: Boolean = true,
    val aoMudarGrade: (Boolean) -> Unit = {},
)

private fun LazyGridScope.listaMusicas(ms: List<Musica>, nome: String, local: BibliotecaLocal, cabecalho: String, vazio: @Composable () -> Unit) {
    if (ms.isEmpty()) { item(span = { GridItemSpan(maxLineSpan) }) { vazio() }; return }
    item(span = { GridItemSpan(maxLineSpan) }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(cabecalho, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { local.aoTocar(ms, 0, nome) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.PlayArrow, null)
                Text(tr("Tocar tudo"), Modifier.padding(start = 6.dp))
            }
        }
    }
    if (local.grade) itemsIndexed(ms, key = { _, m -> nome + m.id }) { i, m ->
        BlocoMusica(m, m.id == local.tocandoId, { local.aoSegurar(m) }, Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) { local.aoTocar(ms, i, nome) }
    } else itemsIndexed(ms, key = { _, m -> nome + m.id }, span = { _, _ -> GridItemSpan(maxLineSpan) }) { i, m ->
        Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) { LinhaMusica(m, tocandoAgora = m.id == local.tocandoId, aoSegurar = { local.aoSegurar(m) }) { local.aoTocar(ms, i, nome) } }
    }
}

/** Música como cartão de capa quadrada, para a Biblioteca em duas colunas. */
@Composable
private fun BlocoMusica(m: Musica, tocandoAgora: Boolean, aoSegurar: () -> Unit, modifier: Modifier = Modifier, aoClicar: () -> Unit) {
    val sel = LocalSelecao.current
    val selecionando = sel?.ativa == true
    val marcada = selecionando && sel.marcada(m)
    Column(
        modifier.clicavelAnimado(
            RoundedCornerShape(22.dp),
            aoSegurar = if (selecionando) ({ sel.alternar(m) }) else aoSegurar,
            aoClicar = { if (selecionando) sel.alternar(m) else aoClicar() },
        ).background(if (marcada) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .semantics { if (selecionando) stateDescription = if (marcada) tr("Selecionada") else tr("Não selecionada") }
            .padding(6.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            Capa(m.copy(capaUrl = miniatura(m.capaUrl, 360)), Modifier.fillMaxSize(), RoundedCornerShape(18.dp))
            if (marcada) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = .82f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        val apoio = if (marcada) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        Text(nomeDaMusica(m), Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = if (marcada) MaterialTheme.colorScheme.onSecondaryContainer else if (tocandoAgora) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        Text(m.artista, Modifier.padding(horizontal = 2.dp), style = MaterialTheme.typography.bodySmall, color = apoio, maxLines = 1, overflow = TextOverflow.Ellipsis)
        NumerosDaMusica(m.videoId, Modifier.padding(horizontal = 2.dp), tamanho = 11.sp, cor = apoio)
    }
}

@Composable
private fun BlocoNova(modifier: Modifier = Modifier, texto: String = tr("Nova playlist"), icone: ImageVector = Icons.Rounded.Add, aoClicar: () -> Unit) {
    Surface(onClick = aoClicar, shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.aspectRatio(1f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icone, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            Text(texto, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp)
        }
    }
}

@Composable
private fun BlocoItem(i: ItemYt, forma: Shape?, aoClicar: () -> Unit) {
    Column(Modifier.clicavelAnimado(RoundedCornerShape(24.dp), aoClicar = aoClicar).padding(horizontal = 8.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Capa(i.capaUrl, 0, Modifier.fillMaxWidth().aspectRatio(1f).padding(horizontal = if (forma == CircleShape) 12.dp else 0.dp), forma ?: RoundedCornerShape(24.dp))
        Text(i.titulo, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (i.subtitulo.isNotBlank() && forma != CircleShape) Text(i.subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BlocoGostei(detalhe: String, aoClicar: () -> Unit) {
    Surface(onClick = aoClicar, shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.aspectRatio(1f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(Icons.Rounded.Favorite, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Column {
                Text(tr("Gostei"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(detalhe, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

/** Convite para conectar a conta, no topo da Biblioteca quando não há conta. */
@Composable
fun CartaoConectar(aoConectar: () -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Traga sua música do YouTube Music"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                tr("Entre na sua conta para trazer as curtidas e playlists de lá."),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = aoConectar, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Conectar YouTube Music")) }
        }
    }
}

@Composable
private fun BlocoPlaylist(p: Playlist, aoClicar: () -> Unit) {
    Box(Modifier.aspectRatio(1f).clicavelAnimado(RoundedCornerShape(26.dp), aoClicar = aoClicar)) {
        Capa(p.capaUrl, p.capa, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.3f to Color.Transparent, 0.65f to Color.Black.copy(alpha = .62f), 1f to Color.Black.copy(alpha = .86f))))
        Row(
            Modifier.padding(10.dp).clip(RoundedCornerShape(13.dp)).background(Color.Black.copy(alpha = .55f)).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val icone = when (p.origem) {
                Origem.YtMusic -> Icons.Rounded.Sync
                Origem.NoApp -> Icons.Rounded.Smartphone
                Origem.Baixada -> Icons.Rounded.DownloadDone
            }
            Icon(icone, null, Modifier.size(14.dp), tint = Color.White)
            Text(p.origem.rotulo, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(p.nome, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (p.detalhe.isNotBlank()) Text(p.detalhe, color = Color(0xFFECECEC), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun Vazio(titulo: String, texto: String, humor: HumorMascote = HumorMascote.Dormindo) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Mascote(humor, Modifier.width(150.dp))
        Text(titulo, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(texto, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
