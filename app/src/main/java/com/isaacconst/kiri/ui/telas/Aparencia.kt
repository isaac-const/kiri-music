package com.isaacconst.kiri.ui.telas

import androidx.compose.ui.semantics.contentDescription
import com.isaacconst.kiri.EstadoTocador
import com.isaacconst.kiri.dados.EstiloMini
import com.isaacconst.kiri.dados.Exemplos
import com.isaacconst.kiri.ui.MiniPlayer
import androidx.compose.foundation.clickable
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.R
import com.isaacconst.kiri.dados.Ajustes
import com.isaacconst.kiri.dados.CorFixa
import com.isaacconst.kiri.dados.FormatoCapa
import com.isaacconst.kiri.dados.Intensidade
import com.isaacconst.kiri.dados.Tema
import com.isaacconst.kiri.ui.Capa
import com.isaacconst.kiri.ui.Paleta
import com.isaacconst.kiri.ui.escuro
import com.isaacconst.kiri.ui.esquema
import com.isaacconst.kiri.ui.estilo
import com.isaacconst.kiri.ui.forma
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec

@Composable
private fun Cartao(conteudo: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp).fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) { conteudo() }
    }
}

@Composable
private fun LinhaChave(titulo: String, texto: String, ligado: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(ligado, aoMudar, thumbContent = if (ligado) ({ Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }) else null)
    }
}

@Composable
private fun <T> Segmentos(opcoes: List<T>, atual: T, rotulo: (T) -> String, aoEscolher: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        opcoes.forEachIndexed { i, o ->
            SegmentedButton(selected = o == atual, onClick = { aoEscolher(o) }, shape = SegmentedButtonDefaults.itemShape(i, opcoes.size)) { Text(rotulo(o), maxLines = 1) }
        }
    }
}

/** Bolinha com as cores que uma semente gera: primária em cima, container embaixo. */
@Composable
private fun BolinhaCor(semente: Color, ajustes: Ajustes, selecionada: Boolean, modifier: Modifier = Modifier) {
    val esquema = Paleta(semente).esquema(ajustes)
    Box(
        modifier.size(56.dp).then(if (selecionada) Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface), CircleShape).padding(5.dp) else Modifier).clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().background(esquema.primary))
            Box(Modifier.weight(1f).fillMaxWidth().background(esquema.primaryContainer))
        }
        if (selecionada) Box(Modifier.size(28.dp).clip(CircleShape).background(esquema.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = esquema.onPrimary)
        }
    }
}

@Composable
fun TelaAparencia(ajustes: Ajustes, sementes: Map<String, Paleta>, aoVoltar: () -> Unit, aoMudar: ((Ajustes) -> Ajustes) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        CabecalhoVoltar(aoVoltar, "Aparência")
        Cartao {
            LinhaChave(
                "Cor da música tocando",
                if (ajustes.corDaMusica) "O app pega as cores da capa e muda junto com a música." else "Desligada. O app usa a cor fixa abaixo.",
                ajustes.corDaMusica,
            ) { v -> aoMudar { it.copy(corDaMusica = v) } }
            if (ajustes.corDaMusica) {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(R.drawable.capa_c11 to "Praia", R.drawable.capa_c12 to "Noite", R.drawable.capa_c07 to "Névoa", R.drawable.capa_c16 to "Campo").forEach { (capa, nome) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Capa(capa, Modifier.size(64.dp), CircleShape)
                            sementes["res:$capa"]?.let { s ->
                                val e = s.esquema(ajustes)
                                Row(Modifier.padding(top = 8.dp)) {
                                    listOf(e.primary, e.primaryContainer, e.tertiaryContainer).forEachIndexed { i, c ->
                                        Box(Modifier.offset(x = (-4 * i).dp).size(20.dp).clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape).background(c))
                                    }
                                }
                            }
                            Text(nome, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (!ajustes.corDaMusica) Cartao {
            Text("Cor fixa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                CorFixa.entries.forEach { c ->
                    val sel = c == ajustes.corFixa
                    Surface(onClick = { aoMudar { it.copy(corFixa = c) } }, shape = RoundedCornerShape(16.dp), color = Color.Transparent) {
                        Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            BolinhaCor(c.semente, ajustes, sel)
                            Text(c.rotulo, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge, color = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Text("Azul é a cor padrão do app.", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Cartao {
            Text("Estilo da cor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Column(Modifier.padding(top = 8.dp)) {
                Intensidade.entries.forEach { e ->
                    val sel = e == ajustes.intensidade
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
                            .selectable(sel, role = Role.RadioButton) { aoMudar { it.copy(intensidade = e) } }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = sel, onClick = null)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(e.rotulo, style = MaterialTheme.typography.titleSmall)
                            Text(e.detalhe, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Cartao {
            Text("Tema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Segmentos(Tema.entries, ajustes.tema, { it.rotulo }) { v -> aoMudar { it.copy(tema = v) } }
            Box(Modifier.height(14.dp))
            LinhaChave("Preto total", "Fundo preto no tema escuro", ajustes.pretoTotal) { v -> aoMudar { it.copy(pretoTotal = v) } }
        }
        Cartao {
            Text("Mini player", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            val exemplo = remember { EstadoTocador(fila = listOf(Exemplos.umiNoMukou), posicaoMs = 98_000, tocando = true) }
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EstiloMini.entries.forEach { e ->
                    val sel = e == ajustes.estiloMini
                    Surface(
                        onClick = { aoMudar { it.copy(estiloMini = e) } }, shape = RoundedCornerShape(20.dp),
                        color = if (sel) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (sel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { selected = sel; role = Role.RadioButton },
                    ) {
                        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(e.rotulo, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                RadioButton(sel, onClick = null, Modifier.padding(12.dp))
                            }
                            // Prévia de verdade do mini player, só para ver: os toques vão para a escolha.
                            Box(Modifier.clip(RoundedCornerShape(if (e == EstiloMini.Barra) 12.dp else 0.dp)).clearAndSetSemantics {}) {
                                MiniPlayer(exemplo, aoAbrir = {}, aoTocarPausar = {}, aoProxima = {}, estilo = e)
                                Box(Modifier.matchParentSize().clickable { aoMudar { it.copy(estiloMini = e) } })
                            }
                        }
                    }
                }
            }
        }
        Cartao {
            Text("Formato da capa no player", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormatoCapa.entries.forEach { f ->
                    val sel = f == ajustes.formatoCapa
                    Surface(
                        onClick = { aoMudar { it.copy(formatoCapa = f) } }, shape = RoundedCornerShape(20.dp),
                        color = if (sel) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (sel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.weight(1f).height(108.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Capa(R.drawable.capa_c11, Modifier.size(52.dp), f.forma())
                            Text(f.rotulo, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
        Cartao {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Canvas no player", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Trecho do clipe em loop, sem som, no lugar da capa. Baixa só alguns segundos de cada música.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(ajustes.canvas, { v -> aoMudar { it.copy(canvas = v) } }, Modifier.semantics { contentDescription = "Canvas no player" })
            }
        }
    }
}
