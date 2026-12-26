package com.isaacconst.kiri.ui

import com.isaacconst.kiri.idioma.tr
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Sensors

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.dados.ArtistaRef
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.dados.Playlist
import com.isaacconst.kiri.dados.PlaylistApp
import com.isaacconst.kiri.jukebox.Jukebox
import com.isaacconst.kiri.zoeira.Zoeira
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.semantics.Role

/** O que dá para fazer com uma música, aberto ao segurar uma linha ou pelo player. */
class AcoesMusica(
    val tocarDepois: (List<Musica>) -> Unit,
    val porNaFila: (List<Musica>) -> Unit,
    val radio: (Musica) -> Unit,
    val baixar: (List<Musica>) -> Unit,
    val apagarDownload: (Musica) -> Unit,
    val escolherPlaylist: (List<Musica>) -> Unit,
    val remover: (String, List<Musica>) -> Unit,
    val selecionar: (Musica) -> Unit,
    val verArtista: (Musica) -> Unit,
    val compartilhar: (Musica) -> Unit,
    val jukebox: (Musica) -> Unit,
    val zoeira: (Musica) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuMusica(
    m: Musica,
    baixada: Boolean,
    progresso: Float?,
    /** ID da playlist do app aberta, para mostrar "Remover desta playlist". */
    playlistAtual: String?,
    /** Falso no player: lá não há lista para selecionar. */
    podeSelecionar: Boolean,
    /** Se o canvas está ligado; null fora do player, onde a opção não aparece. */
    canvas: Boolean? = null,
    aoCanvas: (Boolean) -> Unit = {},
    acoes: AcoesMusica,
    aoFechar: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = aoFechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp).verticalScroll(rememberScrollState())) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Capa(m, Modifier.size(56.dp), RoundedCornerShape(12.dp))
                Column(Modifier.padding(start = 14.dp)) {
                    Text(nomeDaMusica(m), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(m.artista, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(Modifier.padding(top = 12.dp, bottom = 4.dp))
            if (m.id.startsWith(Jukebox.PREFIXO_ID)) {
                // O item do Jukebox não é uma música que se possa enfileirar, baixar ou guardar: só volta para a tela dele.
                Opcao(Icons.Rounded.AllInclusive, tr("Abrir o Jukebox infinito")) { aoFechar(); acoes.jukebox(m) }
                return@Column
            }
            if (m.id.startsWith(Zoeira.PREFIXO_ID)) {
                // O cover também é um arquivo passageiro: daqui só se faz outro.
                Opcao(Icons.Rounded.GraphicEq, tr("Fazer outro cover")) { aoFechar(); acoes.zoeira(m) }
                return@Column
            }
            if (canvas != null && m.videoId != null) Opcao(
                if (canvas) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam, if (canvas) tr("Desligar o canvas") else tr("Ligar o canvas"),
            ) { aoCanvas(!canvas); aoFechar() }
            Opcao(Icons.AutoMirrored.Rounded.QueueMusic, tr("Tocar depois da atual")) { acoes.tocarDepois(listOf(m)); aoFechar() }
            Opcao(Icons.AutoMirrored.Rounded.PlaylistPlay, tr("Adicionar ao fim da fila")) { acoes.porNaFila(listOf(m)); aoFechar() }
            if (m.videoId != null) Opcao(Icons.Rounded.Sensors, tr("Tocar o rádio da música")) { acoes.radio(m); aoFechar() }
            if (m.tocavel) Opcao(Icons.Rounded.AllInclusive, tr("Jukebox infinito")) { aoFechar(); acoes.jukebox(m) }
            if (m.tocavel) Opcao(Icons.Rounded.GraphicEq, tr("Cover com outro som")) { aoFechar(); acoes.zoeira(m) }
            Opcao(Icons.AutoMirrored.Rounded.PlaylistAdd, tr("Adicionar a uma playlist")) { aoFechar(); acoes.escolherPlaylist(listOf(m)) }
            if (podeSelecionar) Opcao(Icons.Rounded.Checklist, tr("Selecionar várias")) { aoFechar(); acoes.selecionar(m) }
            if (playlistAtual != null) Opcao(Icons.Rounded.RemoveCircleOutline, tr("Remover desta playlist")) { acoes.remover(playlistAtual, listOf(m)); aoFechar() }
            if (m.videoId != null) {
                Opcao(Icons.Rounded.Person, tr("Ver o artista")) { aoFechar(); acoes.verArtista(m) }
                Opcao(Icons.Rounded.Share, tr("Compartilhar")) { aoFechar(); acoes.compartilhar(m) }
                when {
                    progresso != null -> Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        Text(tr("Baixando, {0}%", (progresso * 100).toInt()), style = MaterialTheme.typography.bodyLarge)
                        LinearProgressIndicator(progress = { progresso }, Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                    baixada -> Opcao(Icons.Rounded.Delete, tr("Apagar o download")) { acoes.apagarDownload(m); aoFechar() }
                    else -> Opcao(Icons.Rounded.Download, tr("Baixar para ouvir sem internet")) { acoes.baixar(listOf(m)); aoFechar() }
                }
            }
        }
    }
}

/** Quando a música tem mais de um artista, escolhe qual página abrir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscolherArtista(artistas: List<ArtistaRef>, aoEscolher: (ArtistaRef) -> Unit, aoFechar: () -> Unit) {
    ModalBottomSheet(onDismissRequest = aoFechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp).verticalScroll(rememberScrollState())) {
            Text(tr("Ver qual artista?"), Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            artistas.forEach { a -> Opcao(Icons.Rounded.Person, a.nome) { aoFechar(); aoEscolher(a) } }
        }
    }
}

/** Escolhe a playlist do app que recebe uma ou várias músicas (ou cria uma nova com elas). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscolherPlaylist(
    ms: List<Musica>, playlists: List<PlaylistApp>, aoEscolher: (PlaylistApp) -> Unit, aoNova: (String, Boolean) -> Unit, aoFechar: () -> Unit,
    playlistsYt: List<Playlist> = emptyList(), aoEscolherYt: (Playlist) -> Unit = {},
) {
    var criando by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = aoFechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp).verticalScroll(rememberScrollState())) {
            Text(
                if (ms.size == 1) tr("Adicionar {0} a", ms[0].titulo) else tr("Adicionar {0} a", qtd(ms.size)),
                Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            )
            Opcao(Icons.Rounded.Add, tr("Nova playlist")) { criando = true }
            if (playlistsYt.isNotEmpty() && playlists.isNotEmpty()) Rotulo(tr("No app"))
            playlists.forEach { p ->
                val ids = p.musicas.map { it.id }.toSet()
                val faltam = ms.count { it.id !in ids }
                Opcao(
                    Icons.AutoMirrored.Rounded.QueueMusic, p.nome,
                    detalhe = if (faltam == 0) tr("Já estão nela") else qtd(p.musicas.size), enabled = faltam > 0,
                ) { aoEscolher(p); aoFechar() }
            }
            if (playlistsYt.isNotEmpty()) {
                // Só músicas do YouTube Music entram nas playlists da conta; as do aparelho ficam de fora.
                val podem = ms.any { it.videoId != null }
                Rotulo(tr("No YouTube Music"))
                playlistsYt.forEach { p ->
                    Opcao(
                        Icons.AutoMirrored.Rounded.QueueMusic, p.nome,
                        detalhe = if (podem) null else tr("Só músicas do YouTube Music"), enabled = podem,
                    ) { aoEscolherYt(p); aoFechar() }
                }
            }
        }
    }
    if (criando) DialogoNovaPlaylist(aoFechar = { criando = false }) { nome, noYt -> criando = false; aoNova(nome, noYt); aoFechar() }
}

@Composable
private fun Rotulo(texto: String) =
    Text(texto, Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

/** Barra que troca o mini player enquanto há músicas selecionadas. */
@Composable
fun BarraSelecao(
    sel: Selecao,
    emPlaylistDoApp: Boolean,
    aoTocarDepois: () -> Unit,
    aoAdicionar: () -> Unit,
    aoBaixar: () -> Unit,
    aoRemover: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, shadowElevation = 6.dp) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = sel::sair) { Icon(Icons.Rounded.Close, tr("Sair da seleção")) }
                Text(
                    if (sel.itens.isEmpty()) tr("Toque nas músicas") else if (sel.itens.size == 1) tr("1 selecionada") else tr("{0} selecionadas", sel.itens.size),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                )
                if (sel.lista.isNotEmpty()) TextButton(
                    onClick = sel::todas, modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                ) {
                    Text(if (sel.todasMarcadas) tr("Nenhuma") else tr("Todas"))
                }
            }
            val ativo = sel.itens.isNotEmpty()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                AcaoBarra(Icons.AutoMirrored.Rounded.PlaylistAdd, tr("Playlist"), ativo, aoAdicionar)
                AcaoBarra(Icons.AutoMirrored.Rounded.QueueMusic, tr("Tocar depois"), ativo, aoTocarDepois)
                AcaoBarra(Icons.Rounded.Download, tr("Baixar"), ativo && sel.itens.any { it.videoId != null }, aoBaixar)
                if (emPlaylistDoApp) AcaoBarra(Icons.Rounded.RemoveCircleOutline, tr("Remover"), ativo, aoRemover)
            }
        }
    }
}

@Composable
private fun AcaoBarra(icone: ImageVector, texto: String, ativo: Boolean, aoClicar: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = ativo, onClick = aoClicar).widthIn(min = 64.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val cor = LocalContentColor.current.copy(alpha = if (ativo) 1f else .45f)
        Icon(icone, null, tint = cor)
        Text(texto, style = MaterialTheme.typography.labelMedium, color = cor, maxLines = 1, softWrap = false)
    }
}

fun qtd(n: Int) = if (n == 1) tr("1 música") else tr("{0} músicas", n)

@Composable
private fun Opcao(icone: ImageVector, texto: String, detalhe: String? = null, enabled: Boolean = true, aoClicar: () -> Unit) {
    val cor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    ListItem(
        headlineContent = { Text(texto, color = cor) },
        supportingContent = detalhe?.let { { Text(it) } },
        leadingContent = { Icon(icone, null, tint = cor) },
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        modifier = Modifier.padding(horizontal = 8.dp).then(if (enabled) Modifier.clickableArredondado(aoClicar) else Modifier),
    )
}

private fun Modifier.clickableArredondado(aoClicar: () -> Unit) = clip(RoundedCornerShape(16.dp)).clickable(onClick = aoClicar)

/** Onde criar a playlist: só dá escolher com a conta do YouTube Music conectada. */
class DestinoPlaylist(val podeNoYt: Boolean = false, val padraoNoYt: Boolean = false)

val LocalDestinoPlaylist = compositionLocalOf { DestinoPlaylist() }

/**
 * Pede o nome de uma playlist. Para criar ([escolherDestino]), com a conta conectada, pergunta também
 * onde: só no app ou no YouTube Music; [aoCriar] recebe o nome e se é no YouTube Music.
 */
@Composable
fun DialogoNovaPlaylist(
    aoFechar: () -> Unit, titulo: String = tr("Nova playlist"), inicial: String = "", confirmar: String = tr("Criar"),
    escolherDestino: Boolean = true, aoCriar: (String, Boolean) -> Unit,
) {
    var nome by remember { mutableStateOf(inicial) }
    val destino = LocalDestinoPlaylist.current
    val mostrar = escolherDestino && destino.podeNoYt
    var noYt by remember { mutableStateOf(destino.padraoNoYt) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo) },
        text = {
            Column {
                OutlinedTextField(nome, { nome = it.take(60) }, label = { Text(tr("Nome")) }, singleLine = true)
                if (mostrar) {
                    Text(tr("Onde criar"), Modifier.padding(top = 16.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OpcaoDestino(tr("Só no app"), tr("Fica neste aparelho e no backup do Kiri."), !noYt) { noYt = false }
                    OpcaoDestino(tr("No YouTube Music"), tr("Aparece também no YouTube Music e nos seus outros aparelhos."), noYt) { noYt = true }
                }
            }
        },
        confirmButton = { TextButton(onClick = { aoCriar(nome.trim(), mostrar && noYt) }, enabled = nome.isNotBlank()) { Text(confirmar) } },
        dismissButton = { TextButton(onClick = aoFechar) { Text(tr("Cancelar")) } },
    )
}

@Composable
private fun OpcaoDestino(titulo: String, texto: String, marcada: Boolean, aoEscolher: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).selectable(marcada, role = Role.RadioButton, onClick = aoEscolher).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(marcada, null)
        Column(Modifier.padding(start = 12.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
