package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.txt
import com.isaacconst.kiri.idioma.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import com.isaacconst.kiri.dados.Qualidade
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.FonteLetra
import com.isaacconst.kiri.dados.OrigemRomaji

private val explicaFonte = mapOf(
    FonteLetra.Auto to txt("Usa a primeira que achar: LrcLib, NetEase, KuGou e YouTube Music"),
    FonteLetra.LrcLib to txt("Banco aberto de letras sincronizadas"),
    FonteLetra.NetEase to txt("Muitas músicas japonesas com romaji pronto"),
    FonteLetra.KuGou to txt("Catálogo grande, às vezes com romaji"),
    FonteLetra.YtMusic to txt("Letra do próprio YouTube Music, quando tem tempo marcado"),
)
private val explicaRomaji = mapOf(
    OrigemRomaji.Automatico to txt("Separado por palavra, com a leitura dos kanji"),
    OrigemRomaji.DaFonte to txt("Usa o romaji do NetEase ou do KuGou quando a letra tiver"),
)

@Composable
fun TelaAjustesLetras(ajustes: Ajustes, aoVoltar: () -> Unit, aoMudar: ((Ajustes) -> Ajustes) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Text(tr("Letras e romaji"), Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
        Grupo(tr("Fonte preferida")) {
            FonteLetra.entries.forEach { f ->
                Opcao(f.rotulo, explicaFonte[f]?.let { tr(it) }.orEmpty(), ajustes.fonteLetra == f) { aoMudar { it.copy(fonteLetra = f) } }
            }
        }
        Grupo("Romaji") {
            OrigemRomaji.entries.forEach { o ->
                Opcao(o.rotulo, explicaRomaji[o]?.let { tr(it) }.orEmpty(), ajustes.origemRomaji == o) { aoMudar { it.copy(origemRomaji = o) } }
            }
        }
        Grupo(tr("Nomes das músicas")) {
            Interruptor(tr("Nomes japoneses em romaji"), tr("Nas listas, no player e na notificação"), ajustes.nomesRomaji) { v -> aoMudar { it.copy(nomesRomaji = v) } }
        }
        Grupo(tr("Tradução")) {
            Interruptor(tr("Mostrar tradução em português"), "", ajustes.traducao) { v -> aoMudar { it.copy(traducao = v) } }
        }
    }
}

/** Reprodução e áudio: qualidade, volume, silêncio, o que toca quando a fila acaba e o que fazer ao fechar. */
@Composable
fun TelaReproducao(ajustes: Ajustes, aoVoltar: () -> Unit, aoMudar: ((Ajustes) -> Ajustes) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar)
        Text(tr("Reprodução e áudio"), Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
        Grupo(tr("Qualidade do streaming")) {
            Qualidade.entries.forEach { q -> Opcao(q.rotulo, q.detalhe, ajustes.qualidade == q) { aoMudar { it.copy(qualidade = q) } } }
        }
        Grupo(tr("Tocador")) {
            Interruptor(tr("Igualar o volume"), tr("Músicas baixas e altas tocam no mesmo nível"), ajustes.normalizarVolume) { v -> aoMudar { it.copy(normalizarVolume = v) } }
            Interruptor(tr("Pular silêncio"), tr("Corta as pausas longas dentro da música"), ajustes.pularSilencio) { v -> aoMudar { it.copy(pularSilencio = v) } }
            Interruptor(tr("Continuar de onde parou"), tr("Ao abrir o app, volta para a fila e a posição de antes"), ajustes.retomarFila) { v -> aoMudar { it.copy(retomarFila = v) } }
            Interruptor(tr("Pular música com erro"), tr("Se uma música não tocar, vai para a próxima"), ajustes.pularErro) { v -> aoMudar { it.copy(pularErro = v) } }
        }
        Grupo(tr("Quando a fila acabar")) {
            Interruptor(tr("Continuar tocando"), tr("Entram músicas novas para o som não parar"), ajustes.radioInfinito) { v -> aoMudar { it.copy(radioInfinito = v) } }
            if (ajustes.radioInfinito) com.isaacconst.kiri.dados.ModoFila.entries.forEach { m -> Opcao(m.rotulo, m.detalhe, ajustes.modoFila == m) { aoMudar { it.copy(modoFila = m) } } }
        }
        Grupo(tr("Entre as músicas")) {
            Interruptor(tr("Crossfade"), tr("A próxima música entra enquanto a atual termina"), ajustes.crossfade) { v -> aoMudar { it.copy(crossfade = v) } }
            if (ajustes.crossfade) listOf(3, 5, 8, 12).forEach { sg -> Opcao(tr("{0} segundos", sg), "", ajustes.crossfadeSegundos == sg) { aoMudar { it.copy(crossfadeSegundos = sg) } } }
        }
        Grupo(tr("Conteúdo")) {
            Interruptor(tr("Esconder músicas explícitas"), tr("Some da busca, do Início, das rádios, dos álbuns e das playlists do YouTube Music. O que você já salvou ou baixou continua"), ajustes.esconderExplicitas) { v -> aoMudar { it.copy(esconderExplicitas = v) } }
        }
        Grupo(tr("Timer e saída")) {
            Interruptor(tr("Baixar o volume no fim do timer"), tr("O som diminui aos poucos antes de parar"), ajustes.timerSuave) { v -> aoMudar { it.copy(timerSuave = v) } }
            Interruptor(tr("Parar ao fechar o app"), tr("Ao tirar o Kiri dos apps recentes"), ajustes.pararAoFechar) { v -> aoMudar { it.copy(pararAoFechar = v) } }
        }
    }
}

@Composable
internal fun Interruptor(titulo: String, texto: String, ligado: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(ligado, role = Role.Switch, onValueChange = aoMudar).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            if (texto.isNotEmpty()) Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(ligado, null)
    }
}

@Composable
internal fun Grupo(titulo: String, conteudo: @Composable () -> Unit) {
    Text(titulo, Modifier.padding(start = 24.dp, top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { conteudo() }
    }
}

@Composable
internal fun Opcao(titulo: String, texto: String, sel: Boolean, aoEscolher: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(sel, role = Role.RadioButton, onClick = aoEscolher).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(sel, null, Modifier.padding(end = 12.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            if (texto.isNotEmpty()) Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
