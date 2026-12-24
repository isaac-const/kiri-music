package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.BibliotecaYt
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.ContaYt
import com.isaacconst.kiri.ui.AlertDialog
import com.isaacconst.kiri.ui.Capa

/**
 * Conta do YouTube Music e o que vem dela. Sair da conta fica por último e pede confirmação,
 * para não ser a primeira coisa que aparece ao abrir a tela.
 */
@Composable
fun TelaConta(
    conta: ContaYt?, biblioteca: BibliotecaYt, ajustes: Ajustes, aoVoltar: () -> Unit,
    aoMudar: ((Ajustes) -> Ajustes) -> Unit, aoEntrar: () -> Unit, aoAtualizar: () -> Unit, aoSair: () -> Unit,
) {
    var confirmarSaida by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Text(tr("Conta e sincronização"), Modifier.padding(start = 20.dp, top = 12.dp, bottom = 12.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (conta?.foto != null) Capa(conta.foto, 0, Modifier.size(52.dp), CircleShape)
                else Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.primaryContainer)
                }
                Column(Modifier.weight(1f)) {
                    Text(conta?.nome ?: tr("Nenhuma conta conectada"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        if (conta == null) tr("O Kiri toca sem conta também") else (conta.email ?: tr("YouTube Music conectado")),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        if (conta == null) {
            Grupo(tr("Ao entrar")) {
                Nota(tr("As músicas que você curtir no YouTube Music viram o coração do player."))
                Nota(tr("Suas playlists, álbuns e artistas salvos aparecem na Biblioteca."))
                Nota(tr("Dá para criar playlists direto no YouTube Music e adicionar músicas a elas."))
            }
            Button(onClick = aoEntrar, modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp).fillMaxWidth().heightIn(min = 52.dp)) { Text(tr("Entrar no YouTube Music")) }
            Nota(tr("O login acontece na página do próprio YouTube Music. A sessão fica só neste aparelho e não entra no backup."))
        } else {
            Grupo(tr("O que vem da conta")) {
                Contagem(tr("Músicas curtidas"), biblioteca.curtidas.size)
                Contagem(tr("Playlists"), biblioteca.playlists.size)
                Contagem(tr("Álbuns salvos"), biblioteca.albuns.size)
                Contagem(tr("Artistas salvos"), biblioteca.artistas.size)
                LinhaAcao(
                    tr("Atualizar agora"),
                    when {
                        biblioteca.carregando -> tr("Atualizando…")
                        biblioteca.erro != null -> biblioteca.erro
                        else -> tr("Traz de novo o que mudou no YouTube Music")
                    },
                    tr("Atualizar"), !biblioteca.carregando, aoAtualizar,
                )
            }
            Grupo(tr("Onde criar novas playlists")) {
                Opcao(tr("Só no app"), tr("Fica neste aparelho e entra no backup"), !ajustes.playlistNoYt) { aoMudar { it.copy(playlistNoYt = false) } }
                Opcao(tr("No YouTube Music"), tr("Aparece também no site e nos seus outros aparelhos"), ajustes.playlistNoYt) { aoMudar { it.copy(playlistNoYt = true) } }
            }
            Nota(tr("Ao criar uma playlist, o Kiri ainda pergunta de novo, já com esta opção marcada."))
            Grupo(tr("Conta")) {
                LinhaAcao(tr("Sair do YouTube Music"), tr("Nada é apagado na sua conta"), tr("Sair")) { confirmarSaida = true }
            }
        }
    }
    if (confirmarSaida) AlertDialog(
        onDismissRequest = { confirmarSaida = false },
        confirmButton = { TextButton(onClick = { confirmarSaida = false; aoSair(); aoVoltar() }) { Text(tr("Sair")) } },
        dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text(tr("Cancelar")) } },
        title = { Text(tr("Sair do YouTube Music?")) },
        text = { Text(tr("Suas curtidas, playlists e artistas da conta somem do app até você entrar de novo. Nada é apagado na sua conta.")) },
    )
}

@Composable
private fun Contagem(titulo: String, quantos: Int) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(quantos.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
