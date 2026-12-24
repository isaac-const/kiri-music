package com.isaacconst.kiri.ui.telas

import com.isaacconst.kiri.idioma.tr
import com.isaacconst.kiri.ui.Esperando
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.isaacconst.kiri.descobrir.ModoDescobrir

private fun ModoDescobrir.icone(): ImageVector = when (this) {
    ModoDescobrir.Surpreenda -> Icons.Rounded.AutoAwesome
    ModoDescobrir.Parecidas -> Icons.Rounded.GraphicEq
    ModoDescobrir.ArtistasNovos -> Icons.Rounded.PersonAdd
    ModoDescobrir.PoucoConhecidos -> Icons.Rounded.Diamond
    ModoDescobrir.Redescobrir -> Icons.Rounded.Restore
}

/** Cartão do Início e do Explorar que leva ao Descobrir. */
@Composable
fun CartaoDescobrir(aoAbrir: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = aoAbrir, modifier = modifier.fillMaxWidth().widthIn(max = 640.dp), shape = RoundedCornerShape(28.dp),
        color = c.secondaryContainer, contentColor = c.onSecondaryContainer,
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Descobrir"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(tr("Músicas e artistas novos, pelo seu gosto"), style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Rounded.ChevronRight, null, Modifier.size(28.dp))
        }
    }
}

/**
 * Descobrir música nova pelo que a pessoa ouve e curte. Cada jeito monta uma lista (aberta como uma
 * playlist, com tocar tudo e misturar); "Sortear e tocar" escolhe um jeito e já começa a tocar.
 */
@Composable
fun TelaDescobrir(
    rodape: PaddingValues, sorteando: Boolean, aoVoltar: () -> Unit,
    aoModo: (ModoDescobrir) -> Unit, aoClima: () -> Unit, aoSortear: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = rodape) {
        item { CabecalhoVoltar(aoVoltar) }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(tr("Descobrir"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    tr("Músicas e artistas novos, escolhidos pelo que você ouve e curte."),
                    Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = aoSortear, enabled = !sorteando, modifier = Modifier.padding(top = 20.dp).fillMaxWidth().heightIn(min = 56.dp)) {
                    if (sorteando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Icon(Icons.Rounded.Casino, null)
                    Text(if (sorteando) tr("Montando a lista") else tr("Sortear e tocar"), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.titleMedium)
                }
                // Montar a lista leva alguns segundos: o mascote mostra que o app continua trabalhando.
                if (sorteando) Esperando(texto = tr("Escolhendo as músicas"))
                Text(tr("Ou escolha um jeito"), Modifier.padding(top = 28.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        ModoDescobrir.entries.forEach { m ->
            item(key = m.name) { Jeito(m.icone(), m.titulo, m.descricao) { aoModo(m) } }
        }
        item(key = "clima") { Jeito(Icons.Rounded.WbCloudy, tr("Um clima aleatório"), tr("Sorteia um clima ou gênero do YouTube Music."), aoClima) }
    }
}

@Composable
private fun Jeito(icone: ImageVector, titulo: String, descricao: String, aoClicar: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = aoClicar, shape = RoundedCornerShape(20.dp), color = c.surfaceContainerHigh,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().widthIn(max = 640.dp).heightIn(min = 72.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(shape = CircleShape, color = c.primaryContainer, contentColor = c.onPrimaryContainer, modifier = Modifier.size(44.dp)) {
                Icon(icone, null, Modifier.padding(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(descricao, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = c.onSurfaceVariant)
        }
    }
}
