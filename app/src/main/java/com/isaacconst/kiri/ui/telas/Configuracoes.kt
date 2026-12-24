package com.isaacconst.kiri.ui.telas

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.rounded.Language
import com.isaacconst.kiri.idioma.Idioma
import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.layout.width
import com.isaacconst.kiri.ui.HumorMascote
import com.isaacconst.kiri.ui.Mascote
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.isaacconst.kiri.dados.ContaYt
import com.isaacconst.kiri.ui.Capa

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import com.isaacconst.kiri.ui.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.R
import com.isaacconst.kiri.ui.Pilula

private data class ItemAjuste(val icone: ImageVector, val titulo: String, val texto: String, val pronto: Boolean = false, val acao: () -> Unit = {})

@Composable
fun CabecalhoVoltar(aoVoltar: () -> Unit, titulo: String? = null) {
    Row(Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = aoVoltar) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Voltar")) }
        if (titulo != null) Text(titulo, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TelaConfiguracoes(conta: ContaYt?, rodape: PaddingValues, aoVoltar: (() -> Unit)?, aoAbrirAparencia: () -> Unit, aoConectar: () -> Unit, aoAbrirConta: () -> Unit, aoAbrirLetras: () -> Unit = {}, aoAbrirReproducao: () -> Unit = {}, aoAbrirEqualizador: () -> Unit = {}, aoAbrirArmazenamento: () -> Unit = {}, aoAbrirPrivacidade: () -> Unit = {}, aoAbrirBackup: () -> Unit = {}, aoAbrirRetro: () -> Unit = {}, atualizacao: String = "", haAtualizacao: Boolean = false, aoAbrirAtualizacao: () -> Unit = {}, idioma: Idioma = Idioma.Sistema, aoIdioma: (Idioma) -> Unit = {}) {
    var sobre by remember { mutableStateOf(false) }
    var escolhendoIdioma by remember { mutableStateOf(false) }
    val versao = LocalContext.current.let { c -> runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull() ?: "" }
    val grupos = listOf(
        listOf(
            ItemAjuste(Icons.Rounded.Palette, tr("Aparência"), tr("Cores, tema e player"), true, aoAbrirAparencia),
            ItemAjuste(Icons.Rounded.Language, tr("Idioma"), idioma.rotulo, true) { escolhendoIdioma = true },
            ItemAjuste(Icons.Rounded.GraphicEq, tr("Reprodução e áudio"), tr("Qualidade, volume, fila e timer"), true, aoAbrirReproducao),
            ItemAjuste(Icons.Rounded.Equalizer, tr("Equalizador"), tr("Graves, agudos e predefinições"), true, aoAbrirEqualizador),
            ItemAjuste(Icons.Rounded.Lyrics, tr("Letras e romaji"), tr("Fonte da letra, romaji e tradução"), true, aoAbrirLetras),
        ),
        listOf(
            ItemAjuste(Icons.Rounded.Sync, tr("Conta e sincronização"), if (conta == null) tr("Entrar no YouTube Music") else tr("Conectado como {0}", conta.nome), true, aoAbrirConta),
            ItemAjuste(Icons.Rounded.Download, tr("Armazenamento"), tr("Áudio guardado, letras e downloads"), true, aoAbrirArmazenamento),
        ),
        listOf(
            ItemAjuste(Icons.Rounded.Shield, tr("Histórico e privacidade"), tr("Histórico, estatísticas e buscas"), true, aoAbrirPrivacidade),
            ItemAjuste(Icons.Rounded.AutoStories, tr("Retrospectiva"), tr("Seu ano ou mês em páginas, quando quiser"), true, aoAbrirRetro),
            ItemAjuste(Icons.Rounded.SettingsBackupRestore, tr("Backup e restauração"), tr("Salvar e restaurar de um arquivo"), true, aoAbrirBackup),
            ItemAjuste(Icons.Rounded.SystemUpdate, tr("Atualizações"), atualizacao.ifEmpty { tr("Versão {0}", versao) }, true, aoAbrirAtualizacao),
            ItemAjuste(Icons.Rounded.Info, tr("Sobre"), tr("Versão {0}", versao), true) { sobre = true },
        ),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = rodape.calculateBottomPadding())) {
        if (aoVoltar != null) CabecalhoVoltar(aoVoltar) else Spacer(Modifier.statusBarsPadding().height(8.dp))
        Text(tr("Configurações"), Modifier.padding(start = 20.dp, top = 12.dp, bottom = 18.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
        Surface(
            onClick = { if (conta == null) aoConectar() else aoAbrirConta() },
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (conta?.foto != null) Capa(conta.foto, 0, Modifier.size(52.dp), CircleShape)
                else Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.primaryContainer)
                }
                Column(Modifier.weight(1f)) {
                    Text(conta?.nome ?: tr("Nenhuma conta conectada"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        if (conta == null) tr("Toque para entrar no YouTube Music") else (conta.email ?: tr("YouTube Music conectado")),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        if (haAtualizacao) Surface(
            onClick = aoAbrirAtualizacao,
            shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).fillMaxWidth(),
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Column(Modifier.weight(1f)) {
                    Text(tr("Nova versão do Kiri"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(tr("Toque para atualizar"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        grupos.forEach { grupo ->
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                grupo.forEachIndexed { i, item ->
                    val forma = when {
                        grupo.size == 1 -> RoundedCornerShape(24.dp)
                        i == 0 -> RoundedCornerShape(24.dp, 24.dp, 6.dp, 6.dp)
                        i == grupo.lastIndex -> RoundedCornerShape(6.dp, 6.dp, 24.dp, 24.dp)
                        else -> RoundedCornerShape(6.dp)
                    }
                    Surface(onClick = item.acao, enabled = item.pronto, shape = forma, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                                Icon(item.icone, null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(item.titulo, style = MaterialTheme.typography.titleMedium)
                                Text(item.texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (item.pronto) Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            else Pilula(tr("Em breve"))
                        }
                    }
                }
            }
        }
    }
    if (escolhendoIdioma) AlertDialog(
        onDismissRequest = { escolhendoIdioma = false },
        confirmButton = { TextButton(onClick = { escolhendoIdioma = false }) { Text(tr("Fechar")) } },
        title = { Text(tr("Idioma")) },
        text = {
            Column {
                Idioma.entries.forEach { i ->
                    Row(
                        Modifier.fillMaxWidth().selectable(i == idioma, role = Role.RadioButton) { aoIdioma(i); escolhendoIdioma = false }.heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(i == idioma, onClick = null)
                        Text(i.rotulo, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
    )
    if (sobre) AlertDialog(
        onDismissRequest = { sobre = false },
        confirmButton = { TextButton(onClick = { sobre = false }) { Text(tr("Fechar")) } },
        icon = { Mascote(HumorMascote.Feliz, Modifier.width(112.dp)) },
        title = { Text(tr("Kiri Music {0}", versao)) },
        text = {
            Text(
                tr("Cliente de música com letras sincronizadas, romaji e tradução.\nToca o YouTube Music, músicas baixadas e arquivos do aparelho."),
                textAlign = TextAlign.Center,
            )
        },
    )
}
