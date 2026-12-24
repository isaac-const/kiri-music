package com.isaacconst.kiri.ui.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.PlaylistAberta
import com.isaacconst.kiri.dados.Musica
import com.isaacconst.kiri.ui.Capa
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.OutlinedButton
import com.isaacconst.kiri.ui.DialogoNovaPlaylist
import com.isaacconst.kiri.ui.ListaDaTela
import androidx.compose.material.icons.rounded.Download
import com.isaacconst.kiri.ui.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import java.text.Normalizer

/** Uma playlist do YouTube Music (ou a lista Gostei), com tocar tudo e tocar em ordem aleatória. */
@Composable
fun TelaPlaylist(
    p: PlaylistAberta?,
    tocandoId: String?,
    rodape: PaddingValues,
    aoVoltar: () -> Unit,
    aoSegurar: (Musica) -> Unit = {},
    aoBaixarTudo: (() -> Unit)? = null,
    aoApagar: (() -> Unit)? = null,
    /** A playlist é da conta do YouTube Music (apagar vale lá, para todos os aparelhos). */
    apagarNoYt: Boolean = false,
    aoSelecionar: () -> Unit = {},
    aoRenomear: ((String) -> Unit)? = null,
    aoAdicionarMusicas: (() -> Unit)? = null,
    /** Link para compartilhar por código QR e o texto que explica o que ele abre; nulo quando não dá para compartilhar. */
    qr: Pair<String, String>? = null,
    /** Pílulas acima da lista (os filtros do Descobrir). */
    filtros: (@Composable () -> Unit)? = null,
    aoTocar: (List<Musica>, Int, Boolean) -> Unit,
) {
    if (p == null) return
    var filtro by remember(p.id) { mutableStateOf("") }
    var ordem by remember(p.id) { mutableStateOf(Ordem.Original) }
    var menuOrdem by remember { mutableStateOf(false) }
    val vistas = remember(p.musicas, filtro, ordem) {
        val q = semAcento(filtro.trim())
        val achadas = if (q.isEmpty()) p.musicas else p.musicas.filter { m -> listOf(m.titulo, m.artista, m.tituloRomaji).any { semAcento(it).contains(q) } }
        when (ordem) {
            Ordem.Original -> achadas
            Ordem.Titulo -> achadas.sortedBy { semAcento(it.titulo) }
            Ordem.Artista -> achadas.sortedBy { semAcento(it.artista) }
            Ordem.Curtas -> achadas.sortedBy { it.duracaoMs }
            Ordem.Longas -> achadas.sortedByDescending { it.duracaoMs }
        }
    }
    ListaDaTela(vistas)
    var renomeando by remember { mutableStateOf(false) }
    if (renomeando && aoRenomear != null) DialogoNovaPlaylist(aoFechar = { renomeando = false }, titulo = "Renomear playlist", inicial = p.nome, confirmar = "Salvar", escolherDestino = false) { nome, _ ->
        renomeando = false; aoRenomear(nome)
    }
    var mostrandoQr by remember { mutableStateOf(false) }
    if (mostrandoQr && qr != null) com.isaacconst.kiri.ui.DialogoQr(p.nome, qr.first, qr.second) { mostrandoQr = false }
    var confirmar by remember { mutableStateOf(false) }
    if (confirmar && aoApagar != null) AlertDialog(
        onDismissRequest = { confirmar = false },
        title = { Text("Apagar a playlist?") },
        text = { Text(if (apagarNoYt) "A playlist ${p.nome} será apagada da sua conta do YouTube Music, em todos os seus aparelhos." else "A playlist ${p.nome} sai do app. As músicas baixadas continuam salvas.") },
        confirmButton = { TextButton(onClick = { confirmar = false; aoApagar() }) { Text("Apagar") } },
        dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
                Spacer(Modifier.weight(1f))
                if (p.musicas.isNotEmpty()) IconButton(onClick = aoSelecionar) { Icon(Icons.Rounded.Checklist, "Selecionar músicas") }
                if (qr != null && p.musicas.isNotEmpty()) IconButton(onClick = { mostrandoQr = true }) { Icon(Icons.Rounded.QrCode2, "Código QR para compartilhar a playlist") }
                if (aoRenomear != null) IconButton(onClick = { renomeando = true }) { Icon(Icons.Rounded.Edit, "Renomear a playlist") }
                if (aoBaixarTudo != null && p.musicas.any { it.videoId != null }) IconButton(onClick = aoBaixarTudo) { Icon(Icons.Rounded.Download, "Baixar todas") }
                if (aoApagar != null) IconButton(onClick = { confirmar = true }) { Icon(Icons.Rounded.Delete, "Apagar a playlist") }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (p.id == "LM") {
                    Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().aspectRatio(1f)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Favorite, null, Modifier.size(80.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                } else {
                    Capa(p.capaUrl ?: p.musicas.firstOrNull()?.capaUrl, 0, Modifier.widthIn(max = 220.dp).fillMaxWidth().aspectRatio(1f), RoundedCornerShape(32.dp))
                }
                Text(p.nome, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (p.subtitulo.isNotBlank()) Text(p.subtitulo, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                if (!p.carregando) Text(
                    if (p.ehPodcast) (if (p.musicas.size == 1) "1 episódio" else "${p.musicas.size} episódios") else if (p.musicas.size == 1) "1 música" else "${p.musicas.size} músicas", Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.padding(top = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { aoTocar(p.musicas, 0, false) }, enabled = p.musicas.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Text("Tocar", Modifier.padding(start = 6.dp))
                    }
                    FilledTonalButton(onClick = { aoTocar(p.musicas, p.musicas.indices.random(), true) }, enabled = p.musicas.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.Shuffle, null)
                        Text("Aleatório", Modifier.padding(start = 6.dp))
                    }
                }
                if (aoAdicionarMusicas != null) OutlinedButton(onClick = aoAdicionarMusicas, Modifier.padding(bottom = 8.dp).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Add, null)
                    Text("Adicionar músicas", Modifier.padding(start = 6.dp))
                }
            }
        }
        if (filtros != null) item { filtros() }
        if (p.musicas.size > 5) item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    filtro, { filtro = it }, Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(28.dp),
                    placeholder = { Text("Buscar nesta playlist") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { if (filtro.isNotEmpty()) IconButton(onClick = { filtro = "" }) { Icon(Icons.Rounded.Close, "Limpar a busca") } },
                )
                Box {
                    IconButton(onClick = { menuOrdem = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, "Ordenar: ${ordem.rotulo}") }
                    DropdownMenu(menuOrdem, { menuOrdem = false }) {
                        Ordem.entries.forEach { o ->
                            DropdownMenuItem(
                                text = { Text(o.rotulo) }, onClick = { ordem = o; menuOrdem = false },
                                trailingIcon = { if (o == ordem) Icon(Icons.Rounded.Check, "Escolhida") },
                            )
                        }
                    }
                }
            }
            if (filtro.isNotBlank() && vistas.isEmpty()) Text("Nada com \"$filtro\" nesta playlist.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            p.carregando -> item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            p.erro != null -> item { Text(p.erro, Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            p.musicas.isEmpty() -> item {
                Vazio("Playlist vazia", if (aoAdicionarMusicas != null) "Toque em Adicionar músicas." else "Nenhuma música por aqui ainda.")
            }
        }
        itemsIndexed(vistas, key = { i, m -> "$i-${m.id}" }) { i, m ->
            LinhaMusica(m, tocandoAgora = m.id == tocandoId, aoSegurar = { aoSegurar(m) }) { aoTocar(vistas, i, false) }
        }
    }
}

private enum class Ordem(val rotulo: String) { Original("Ordem da playlist"), Titulo("Título"), Artista("Artista"), Curtas("Mais curtas"), Longas("Mais longas") }

private fun semAcento(t: String) = Normalizer.normalize(t, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
